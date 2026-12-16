package com.memecommerce.order.infra.prepare.queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.contract.queue.QueuedProductOrder;
import com.memecommerce.order.domain.exception.OrderCustomException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

class ProductOrderQueueAdapterTest {
  private final DynamoDbClient ddb = mock(DynamoDbClient.class);
  private final SqsClient sqs = mock(SqsClient.class);
  private final ProductOrderQueueAdapter adapter =
      new ProductOrderQueueAdapter(
          ddb,
          sqs,
          new ObjectMapper(),
          "receipts",
          "https://sqs.example/queue.fifo",
          Clock.fixed(Instant.parse("2026-09-28T00:00:00Z"), ZoneOffset.UTC));

  @Test
  void sendsAllOrdersForOneProductToSameFifoGroupWithDistinctDedupIds() {
    when(ddb.getItem(any(GetItemRequest.class)))
        .thenAnswer(
            invocation -> {
              GetItemRequest request = invocation.getArgument(0);
              return GetItemResponse.builder()
                  .item(
                      Map.of(
                          "requestId", request.key().get("requestId"),
                          "orderedSub", AttributeValue.fromS("buyer"),
                          "status", AttributeValue.fromS("QUEUED")))
                  .build();
            });
    adapter.enqueue(new QueuedProductOrder("request-1", "buyer", "product-a", "{}"));
    adapter.enqueue(new QueuedProductOrder("request-2", "buyer", "product-a", "{}"));

    ArgumentCaptor<SendMessageRequest> sent = ArgumentCaptor.forClass(SendMessageRequest.class);
    verify(sqs, times(2)).sendMessage(sent.capture());
    assertEquals("product-a", sent.getAllValues().get(0).messageGroupId());
    assertEquals("product-a", sent.getAllValues().get(1).messageGroupId());
    assertEquals("request-1", sent.getAllValues().get(0).messageDeduplicationId());
    assertEquals("request-2", sent.getAllValues().get(1).messageDeduplicationId());
  }

  @Test
  void reusedIdempotencyKeyWithDifferentPayloadIsRejected() {
    when(ddb.putItem(any(PutItemRequest.class)))
        .thenThrow(ConditionalCheckFailedException.builder().message("exists").build());
    when(ddb.getItem(any(GetItemRequest.class)))
        .thenReturn(
            GetItemResponse.builder()
                .item(
                    Map.of(
                        "requestId", AttributeValue.fromS("request-1"),
                        "orderedSub", AttributeValue.fromS("buyer"),
                        "fingerprint", AttributeValue.fromS("not-the-same-payload"),
                        "status", AttributeValue.fromS("QUEUED")))
                .build());

    assertThrows(
        OrderCustomException.class,
        () -> adapter.enqueue(new QueuedProductOrder("request-1", "buyer", "product-a", "{}")));
    verifyNoInteractions(sqs);
  }

  @Test
  void submittingReceiptCanRepublishAfterLeaseRecoveryWithOriginalFifoIdentity() throws Exception {
    var retries = mock(OrderQueueRetryServiceImplV1.class);
    var durable = new ProductOrderQueueAdapter(ddb, sqs, new ObjectMapper(), "receipts", "queue.fifo",
        Clock.fixed(Instant.parse("2026-10-12T00:00:00Z"), ZoneOffset.UTC), retries);
    var order = QueuedProductOrder.of("request-1", "buyer", "product-a", "{}");
    String fingerprint = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
        .digest("buyer\n{}".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    when(retries.initialPut(order)).thenReturn(software.amazon.awssdk.services.dynamodb.model.Put.builder()
        .tableName("retry").item(Map.of("id", AttributeValue.fromS("publish-1"))).build());
    when(ddb.transactWriteItems(any(software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest.class)))
        .thenThrow(software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException.builder().build());
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(Map.of(
        "requestId", AttributeValue.fromS("request-1"), "orderedSub", AttributeValue.fromS("buyer"),
        "status", AttributeValue.fromS("SUBMITTING"), "fingerprint", AttributeValue.fromS(fingerprint))).build());
    var now = Instant.parse("2026-10-12T00:00:00Z");
    var task = com.memecommerce.common.contract.retry.RetryTask.of("publish", "ORDER_PUBLISH", "{}",
        com.memecommerce.common.contract.retry.RetryState.of("PROCESSING", 2, now, now, "LEASE_EXPIRED", "",
            now.plusSeconds(120), "new-owner", now.plusSeconds(3600)));
    when(retries.claim("ORDER_PUBLISH", order)).thenReturn(task);
    durable.enqueue(order);
    var sent = ArgumentCaptor.forClass(SendMessageRequest.class);
    verify(sqs).sendMessage(sent.capture());
    assertEquals("request-1", sent.getValue().messageDeduplicationId());
    assertEquals("product-a", sent.getValue().messageGroupId());
    verify(retries).done(task);
  }
}
