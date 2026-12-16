package com.memecommerce.inventory.infra.export.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.memecommerce.inventory.infra.export.validator.InventoryOutboundValidator;
import com.memecommerce.inventory.port.export.usecase.command.ReserveInventoryCommand;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

class InventorySchemaAccessTest {
  private Map<String, AttributeValue> item() {
    return Map.of("id", AttributeValue.fromS("p#BLACK#XL"), "productId", AttributeValue.fromS("p"),
        "availableQty", AttributeValue.fromN("7"), "reservedQty", AttributeValue.fromN("3"),
        "totalQty", AttributeValue.fromN("10"), "ver", AttributeValue.fromN("2"));
  }

  @Test
  void queryUsesInventoryIdAndKeepsBaseProductSeparate() {
    var ddb = mock(DynamoDbClient.class);
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(item()).build());
    var adapter = new InventoryQueryOutboundAdapterV1(ddb, "inventory", new InventoryOutboundValidator());
    var result = adapter.findById("p#BLACK#XL").orElseThrow();
    var get = ArgumentCaptor.forClass(GetItemRequest.class);
    verify(ddb).getItem(get.capture());
    assertEquals(Map.of("id", AttributeValue.fromS("p#BLACK#XL")), get.getValue().key());
    assertEquals("p#BLACK#XL", result.getInventoryId());
    assertEquals("p", result.getBaseProductId());
  }

  @Test
  void reserveChecksInventoryIdWithoutUsingProductReferenceAsKey() {
    var ddb = mock(DynamoDbClient.class);
    when(ddb.updateItem(any(UpdateItemRequest.class))).thenReturn(UpdateItemResponse.builder().attributes(item()).build());
    var adapter = new InventoryCommandOutboundAdapterV1(ddb, "inventory", new InventoryOutboundValidator());
    adapter.reserve(ReserveInventoryCommand.of("p#BLACK#XL", 1, 2), Instant.parse("2026-10-07T00:00:00Z"));
    var update = ArgumentCaptor.forClass(UpdateItemRequest.class);
    verify(ddb).updateItem(update.capture());
    assertEquals(Map.of("id", AttributeValue.fromS("p#BLACK#XL")), update.getValue().key());
    assertEquals("id", update.getValue().expressionAttributeNames().get("#id"));
    assertTrue(update.getValue().conditionExpression().contains("attribute_exists(#id)"));
  }
}
