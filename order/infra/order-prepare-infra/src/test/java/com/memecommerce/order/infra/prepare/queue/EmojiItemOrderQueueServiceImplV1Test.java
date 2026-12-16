package com.memecommerce.order.infra.prepare.queue;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.contract.retry.RetryState;
import com.memecommerce.common.contract.retry.RetryTask;
import com.memecommerce.platform.aws.ddb.retry.RetryTaskDdbAdapter;
import com.memecommerce.order.contract.queue.QueuedEmojiItemOrder;
import com.memecommerce.order.domain.exception.OrderCustomException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

class EmojiItemOrderQueueServiceImplV1Test {
  final DynamoDbClient ddb = mock(DynamoDbClient.class);
  final SqsClient sqs = mock(SqsClient.class);
  final RetryTaskDdbAdapter retries = mock(RetryTaskDdbAdapter.class);
  final Instant now = Instant.parse("2026-10-30T00:00:00Z");
  final EmojiItemOrderQueueServiceImplV1 adapter = new EmojiItemOrderQueueServiceImplV1(
      new OrderQueueReceiptDdbAdapterV1(ddb, "receipts"), new OrderQueueSqsAdapterV1(sqs, "queue.fifo"),
      retries, Clock.fixed(now, ZoneOffset.UTC), new ObjectMapper());

  void publishable(QueuedEmojiItemOrder order, String status) {
    when(retries.initialPut(any(RetryTask.class))).thenReturn(Put.builder().tableName("retry")
        .item(Map.of("id", AttributeValue.fromS("publish-" + order.requestId()))).build());
    when(retries.createIfAbsent(any())).thenAnswer(i -> i.getArgument(0));
    when(retries.claim("ORDER_PUBLISH#" + order.requestId())).thenReturn(task(order));
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder()
        .item(receipt(order, status)).build());
  }

  static String payload(QueuedEmojiItemOrder order) {
    try { return new ObjectMapper().writeValueAsString(order); }
    catch (Exception e) { throw new IllegalStateException(e); }
  }

  RetryTask task(QueuedEmojiItemOrder order) {
    return RetryTask.of("publish-" + order.requestId(), "ORDER_PUBLISH", payload(order),
        RetryState.of("PROCESSING", 1, now, now, "", "", now.plusSeconds(120),
            "lease-owner", now.plusSeconds(3600)));
  }

  Map<String, AttributeValue> receipt(QueuedEmojiItemOrder order, String status) {
    return Map.of("requestId", AttributeValue.fromS(order.requestId()),
        "orderedSub", AttributeValue.fromS(order.orderedSub()), "status", AttributeValue.fromS(status));
  }

  @Test
  void persistsReceiptAndPublishTaskAtomicallyAndSeparatesTypesInFifo() throws Exception {
    var emoji = QueuedEmojiItemOrder.of("request-1", "buyer", "same-id", "EMOJI", "{}");
    var meme = QueuedEmojiItemOrder.of("request-2", "buyer", "same-id", "MEME_EMOJI", "{}");
    publishable(emoji, "QUEUED");
    adapter.enqueue(emoji);
    publishable(meme, "QUEUED");
    adapter.enqueue(meme);
    var transactions = ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb, times(2)).transactWriteItems(transactions.capture());
    for (var transaction : transactions.getAllValues()) {
      assertEquals(List.of("receipts", "retry"), transaction.transactItems().stream()
          .map(item -> item.put().tableName()).toList());
      assertEquals("attribute_not_exists(requestId)", transaction.transactItems().get(0).put().conditionExpression());
    }
    var sent = ArgumentCaptor.forClass(SendMessageRequest.class);
    verify(sqs, times(2)).sendMessage(sent.capture());
    assertEquals(List.of("EMOJI:same-id", "MEME_EMOJI:same-id"), sent.getAllValues().stream()
        .map(SendMessageRequest::messageGroupId).toList());
    assertEquals(List.of("request-1", "request-2"), sent.getAllValues().stream()
        .map(SendMessageRequest::messageDeduplicationId).toList());
    assertEquals(meme, new ObjectMapper().readValue(sent.getValue().messageBody(), QueuedEmojiItemOrder.class));
  }

  @Test
  void duplicateIdWithDifferentPayloadIsRejectedWithoutSending() {
    var order = QueuedEmojiItemOrder.of("request-1", "buyer", "item", "EMOJI", "{}");
    publishable(order, "QUEUED");
    when(ddb.transactWriteItems(any(TransactWriteItemsRequest.class)))
        .thenThrow(TransactionCanceledException.builder().build());
    var receipt = new HashMap<>(receipt(order, "QUEUED"));
    receipt.put("fingerprint", AttributeValue.fromS("different"));
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(receipt).build());
    assertThrows(OrderCustomException.class, () -> adapter.enqueue(order));
    verifyNoInteractions(sqs);
  }

  @Test
  void recoveryRepublishesOriginalTypeAndDeduplicationIdentity() throws Exception {
    var order = QueuedEmojiItemOrder.of("request-1", "buyer", "item", "MEME_EMOJI", "{}");
    publishable(order, "SUBMITTING");
    when(retries.due("ORDER_PUBLISH", 100)).thenReturn(List.of(task(order)));
    when(ddb.transactWriteItems(any(TransactWriteItemsRequest.class)))
        .thenThrow(TransactionCanceledException.builder().build());
    var receipt = new HashMap<>(receipt(order, "SUBMITTING"));
    receipt.put("fingerprint", AttributeValue.fromS(HexFormat.of().formatHex(
        MessageDigest.getInstance("SHA-256").digest("buyer\n{}".getBytes(StandardCharsets.UTF_8)))));
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(receipt).build());
    adapter.recoverPendingPublishes();
    var sent = ArgumentCaptor.forClass(SendMessageRequest.class);
    verify(sqs).sendMessage(sent.capture());
    assertEquals("MEME_EMOJI:item", sent.getValue().messageGroupId());
    assertEquals("request-1", sent.getValue().messageDeduplicationId());
    verify(retries).done(argThat(task -> task.getId().equals("publish-request-1")));
  }

  @Test
  void publishFailureLeavesDurableRetry() {
    var order = QueuedEmojiItemOrder.of("request-1", "buyer", "item", "EMOJI", "{}");
    publishable(order, "SUBMITTING");
    when(sqs.sendMessage(any(SendMessageRequest.class))).thenThrow(new IllegalStateException("SQS unavailable"));
    assertThrows(OrderCustomException.class, () -> adapter.enqueue(order));
    verify(retries).failed(argThat(task -> task.getId().equals("publish-request-1")),
        eq("QUEUE_PUBLISH_FAILED"), anyString(), eq(true));
    verify(retries, never()).done(any());
  }

  @Test
  void statusCannotBeReadByAnotherBuyer() {
    var order = QueuedEmojiItemOrder.of("request-1", "buyer", "item", "EMOJI", "{}");
    publishable(order, "SUCCEEDED");
    assertTrue(adapter.getStatus("request-1", "another-buyer").isEmpty());
  }
}
