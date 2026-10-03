package com.memecommerce.inventory.infra.consumer.event.repository;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class InventoryStockOutboxLeaseTest {
  @Test void crashedStockConsumerCanReclaimExpiredProcessingLease() {
    DynamoDbClient ddb = mock(DynamoDbClient.class);
    Instant now = Instant.parse("2026-10-02T00:00:00Z");
    var repository = new InventoryOutboxConsumerRepositoryV1(ddb, "outbox");
    assertTrue(repository.tryMarkProcessing("event", now, true));
    var request = ArgumentCaptor.forClass(UpdateItemRequest.class); verify(ddb).updateItem(request.capture());
    assertTrue(request.getValue().conditionExpression().contains("#updatedAt < :leaseExpired"));
    assertEquals(Long.toString(now.minusSeconds(120).toEpochMilli()), request.getValue().expressionAttributeValues().get(":leaseExpired").n());
    when(ddb.updateItem(any(UpdateItemRequest.class))).thenThrow(ConditionalCheckFailedException.builder().build());
    assertFalse(repository.tryMarkProcessing("event", now, true));
  }
}
