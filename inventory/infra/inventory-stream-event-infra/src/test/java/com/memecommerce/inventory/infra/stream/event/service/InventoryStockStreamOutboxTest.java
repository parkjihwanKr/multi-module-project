package com.memecommerce.inventory.infra.stream.event.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.inventory.port.stream.event.usecase.message.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class InventoryStockStreamOutboxTest {
  private final DynamoDbClient ddb = mock(DynamoDbClient.class);
  private final SqsClient sqs = mock(SqsClient.class);
  private final ObjectMapper json = new ObjectMapper();
  private final InventoryOutboxStreamProcessorServiceImplV1 service = new InventoryOutboxStreamProcessorServiceImplV1(sqs, "https://queue", json, ddb, "outbox");

  @Test void stockChangeIsPersistedAsPendingOutboxBeforeQueuePublication() {
    service.recordStockChanges(List.of(new InventoryStockChangedMessage("stream-1", "p#BLACK#M", 1000L)));
    var put = ArgumentCaptor.forClass(PutItemRequest.class); verify(ddb).putItem(put.capture());
    assertEquals("STOCK#stream-1", put.getValue().item().get("id").s());
    assertEquals("INVENTORY_STOCK_CHANGED", put.getValue().item().get("type").s());
    assertEquals("PENDING", put.getValue().item().get("status").s());
    assertEquals("p#BLACK#M", put.getValue().item().get("productId").s());
    verifyNoInteractions(sqs);
  }
  @Test void streamRetryDoesNotOverwriteOutboxOrRecreateStock() {
    when(ddb.putItem(any(PutItemRequest.class))).thenThrow(ConditionalCheckFailedException.builder().build());
    assertDoesNotThrow(() -> service.recordStockChanges(List.of(new InventoryStockChangedMessage("stream-1", "p#BLACK#M", 1000L))));
    verify(ddb, never()).updateItem(any(UpdateItemRequest.class));
    verifyNoInteractions(sqs);
  }
  @Test void onlyPendingOutboxesArePublishedAndSerializationPreservesOptionKey() throws Exception {
    service.publishToQueue(List.of(message("PENDING"), message("DONE"), message("PROCESSING")));
    var send = ArgumentCaptor.forClass(SendMessageRequest.class); verify(sqs).sendMessage(send.capture());
    var payload = json.readTree(send.getValue().messageBody());
    assertEquals("INVENTORY_STOCK_CHANGED", payload.path("type").asText());
    assertEquals("p#BLACK#M", payload.path("productId").asText());
  }
  private InventoryOutboxMessage message(String status) {
    return new InventoryOutboxMessage("event", "INVENTORY_STOCK_CHANGED", status, null, "p#BLACK#M", null,
        null, null, null, null, null, null, null, 1000L);
  }
}
