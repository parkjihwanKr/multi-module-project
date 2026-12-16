package com.memecommerce.inventory.infra.export.repository;

import com.memecommerce.inventory.infra.export.validator.InventoryOutboundValidator;
import com.memecommerce.inventory.port.export.usecase.command.CreateInventoryCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class InventoryVariantCreateTest {
  private final DynamoDbClient ddb = mock(DynamoDbClient.class);
  private final InventoryCommandOutboundAdapterV1 adapter = new InventoryCommandOutboundAdapterV1(ddb, "inventory", new InventoryOutboundValidator());
  private final Instant now = Instant.parse("2026-10-02T00:00:00Z");

  @Test void writesActualCompositePartitionKeyAndInitialCounts() {
    var stock = adapter.create(CreateInventoryCommand.of("p", "BLACK", "M", 3), now);
    var request = ArgumentCaptor.forClass(PutItemRequest.class); verify(ddb).putItem(request.capture());
    var item = request.getValue().item();
    assertEquals("p#BLACK#M", item.get("id").s());
    assertEquals("p", item.get("productId").s());
    assertFalse(item.containsKey("baseProductId"));
    assertEquals("3", item.get("availableQty").n()); assertEquals("3", item.get("totalQty").n());
    assertEquals("0", item.get("reservedQty").n());
    assertEquals("attribute_not_exists(id)", request.getValue().conditionExpression());
    assertEquals("p#BLACK#M", stock.getInventoryId());
  }

  @Test void retryPreservesCurrentReservedStockInsteadOfResettingInitialQuantity() {
    adapter.create(CreateInventoryCommand.of("p", "BLACK", "M", 3), now);
    var request = ArgumentCaptor.forClass(PutItemRequest.class); verify(ddb).putItem(request.capture());
    var current = new HashMap<>(request.getValue().item());
    current.put("availableQty", AttributeValue.fromN("1")); current.put("reservedQty", AttributeValue.fromN("2"));
    when(ddb.putItem(any(PutItemRequest.class))).thenThrow(ConditionalCheckFailedException.builder().build());
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(current).build());
    var retry = adapter.create(CreateInventoryCommand.of("p", "BLACK", "M", 3), now);
    assertEquals(1L, retry.getAvailableQty()); assertEquals(2L, retry.getReservedQty());
    var get = ArgumentCaptor.forClass(GetItemRequest.class); verify(ddb).getItem(get.capture());
    assertTrue(get.getValue().consistentRead());
    assertEquals(Map.of("id", AttributeValue.fromS("p#BLACK#M")), get.getValue().key());
    verify(ddb, never()).updateItem(any(UpdateItemRequest.class));
  }

  @Test void retryCannotChangeInitialAllocation() {
    adapter.create(CreateInventoryCommand.of("p", "BLACK", "M", 3), now);
    var request = ArgumentCaptor.forClass(PutItemRequest.class); verify(ddb).putItem(request.capture());
    when(ddb.putItem(any(PutItemRequest.class))).thenThrow(ConditionalCheckFailedException.builder().build());
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(request.getValue().item()).build());
    assertThrows(IllegalStateException.class, () -> adapter.create(CreateInventoryCommand.of("p", "BLACK", "M", 4), now));
  }
}
