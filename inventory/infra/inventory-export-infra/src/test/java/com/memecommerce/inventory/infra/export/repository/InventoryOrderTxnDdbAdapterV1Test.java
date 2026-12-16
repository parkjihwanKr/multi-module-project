package com.memecommerce.inventory.infra.export.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.memecommerce.inventory.port.export.usecase.command.InventoryOrderTxnCommand;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;

class InventoryOrderTxnDdbAdapterV1Test {
  final DynamoDbClient ddb = mock(DynamoDbClient.class);
  final InventoryOrderTxnDdbAdapterV1 adapter =
      new InventoryOrderTxnDdbAdapterV1(ddb, "inventory", "burst-stock", "general-stock");
  final Instant now = Instant.parse("2026-10-30T00:00:00Z");

  @Test
  void reservePlansCampaignAndQuantityGuardsWithoutMutatingInventory() {
    var update = adapter.plan(new InventoryOrderTxnCommand("option-a", 2, "RESERVE", "BURST", "sale-1", now))
        .item().update();
    assertEquals("burst-stock", update.tableName());
    assertTrue(update.conditionExpression().contains("availableQty >= :qty"));
    assertTrue(update.conditionExpression().contains("campaignId = :campaign"));
    assertEquals(AttributeValue.fromS("sale-1"), update.expressionAttributeValues().get(":campaign"));
    verifyNoInteractions(ddb);
  }

  @Test
  void refundAfterCampaignRotationTargetsGeneralInventoryWithinInventoryBoundary() {
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder()
        .item(Map.of("campaignId", AttributeValue.fromS("next-sale"))).build());
    var update = adapter.plan(new InventoryOrderTxnCommand("option-a", 2, "REFUND", "BURST", "old-sale", now))
        .item().update();
    assertEquals("general-stock", update.tableName());
    assertFalse(update.expressionAttributeValues().containsKey(":campaign"));
    var read = ArgumentCaptor.forClass(GetItemRequest.class);
    verify(ddb).getItem(read.capture());
    assertEquals("burst-stock", read.getValue().tableName());
    verifyNoMoreInteractions(ddb);
  }
}
