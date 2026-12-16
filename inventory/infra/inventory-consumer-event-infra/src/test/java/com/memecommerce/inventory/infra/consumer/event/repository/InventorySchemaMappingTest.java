package com.memecommerce.inventory.infra.consumer.event.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.memecommerce.inventory.infra.consumer.event.mapper.InventoryItemMapper;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

class InventorySchemaMappingTest {
  @Test
  void mapperRoundTripsCompositeIdAndBaseProductReference() {
    var item = Map.of("id", AttributeValue.fromS("p#BLACK#XL"), "productId", AttributeValue.fromS("p"),
        "availableQty", AttributeValue.fromN("7"), "reservedQty", AttributeValue.fromN("3"));
    var result = InventoryItemMapper.toDomain(item);
    assertEquals("p#BLACK#XL", result.getInventoryId());
    var saved = InventoryItemMapper.toItem(result);
    assertEquals(item.get("id"), saved.get("id"));
    assertEquals(item.get("productId"), saved.get("productId"));
    assertFalse(saved.containsKey("baseProductId"));
  }

  @Test
  void reservationReleaseUpdatesInventoryByIdAndRetainsInboxIdempotency() {
    var ddb = mock(DynamoDbClient.class);
    var repository = new InventoryReservationReleaseInboxRepositoryV1(ddb, "inventory", "inbox");
    assertTrue(repository.releaseIfAbsent("event", "p#BLACK#XL", 2, Instant.parse("2026-10-07T00:00:00Z")));
    var tx = ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(tx.capture());
    var update = tx.getValue().transactItems().get(0).update();
    assertEquals(Map.of("id", AttributeValue.fromS("p#BLACK#XL")), update.key());
    assertEquals("id", update.expressionAttributeNames().get("#id"));
    var inbox = tx.getValue().transactItems().get(1).put();
    assertEquals("event", inbox.item().get("id").s());
    assertEquals("attribute_not_exists(#id)", inbox.conditionExpression());
  }
}
