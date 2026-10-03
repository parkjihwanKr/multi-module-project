package com.memecommerce.commerce.catalog.infra.consumer.event.repository;

import com.memecommerce.commerce.catalog.infra.consumer.event.validator.CommerceCatalogConsumerEventDdbValidator;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CatalogStockStatusProjectionTest {
  private final DynamoDbClient ddb = mock(DynamoDbClient.class);
  private final CommerceCatalogConsumerEventDdbAdapterV1 adapter = new CommerceCatalogConsumerEventDdbAdapterV1("catalog", "outbox", ddb, new CommerceCatalogConsumerEventDdbValidator());
  private final Instant now = Instant.parse("2026-10-02T00:00:00Z");
  @Test void temporarySoldOutRemainsVisibleAndInPublicOnSaleListIndex() {
    adapter.patchStockStatus("p", "TEMPORARILY_SOLD_OUT", 2, now);
    var request = captured(); var values = request.expressionAttributeValues();
    assertEquals("PRODUCT#p", request.key().get("id").s());
    assertEquals("TEMPORARILY_SOLD_OUT", values.get(":status").s());
    assertEquals("PRODUCT#ON_SALE", values.get(":index").s());
    assertEquals(Long.toString(now.toEpochMilli()), values.get(":at").n());
    assertTrue(CommerceCatalogStatus.TEMPORARILY_SOLD_OUT.isVisible());
    assertTrue(request.conditionExpression().contains("stockProductVersion < :pv"));
  }
  @Test void soldOutMovesOutOfOnSaleListAndReturnRestoresIndex() {
    adapter.patchStockStatus("p", "SOLD_OUT", 2, now);
    assertEquals("PRODUCT#SOLD_OUT", captured().expressionAttributeValues().get(":index").s());
    clearInvocations(ddb); adapter.patchStockStatus("p", "ON_SALE", 3, now.plusSeconds(1));
    assertEquals("PRODUCT#ON_SALE", captured().expressionAttributeValues().get(":index").s());
  }
  @Test void duplicateAndReverseEventsCannotOverwriteNewerStockProjection() {
    when(ddb.updateItem(any(UpdateItemRequest.class))).thenThrow(ConditionalCheckFailedException.builder().build());
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(Map.of(
        "status", AttributeValue.fromS("ON_SALE"), "stockProductVersion", AttributeValue.fromN("5"),
        "updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())))).build());
    assertDoesNotThrow(() -> adapter.patchStockStatus("p", "SOLD_OUT", 4, now));
    assertDoesNotThrow(() -> adapter.patchStockStatus("p", "ON_SALE", 5, now));
  }
  @Test void missingCatalogFailsSoSqsCanRetryAfterCreation() {
    when(ddb.updateItem(any(UpdateItemRequest.class))).thenThrow(ConditionalCheckFailedException.builder().build());
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().build());
    assertThrows(IllegalStateException.class, () -> adapter.patchStockStatus("p", "SOLD_OUT", 2, now));
  }
  private UpdateItemRequest captured() {
    var request = ArgumentCaptor.forClass(UpdateItemRequest.class); verify(ddb).updateItem(request.capture()); return request.getValue();
  }
}
