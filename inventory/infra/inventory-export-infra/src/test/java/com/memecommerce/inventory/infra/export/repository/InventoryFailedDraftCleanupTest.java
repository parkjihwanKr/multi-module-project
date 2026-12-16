package com.memecommerce.inventory.infra.export.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.memecommerce.inventory.infra.export.validator.InventoryOutboundValidator;
import com.memecommerce.inventory.port.export.usecase.command.CreateInventoryCommand;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

class InventoryFailedDraftCleanupTest {
  private final DynamoDbClient ddb = mock(DynamoDbClient.class);
  private final InventoryCommandOutboundAdapterV1 adapter = new InventoryCommandOutboundAdapterV1(ddb, "inventory", new InventoryOutboundValidator());

  @Test void scansEveryPageAndDeletesOnlyMatchingProductAndUpload() {
    var cursor = Map.of("id", AttributeValue.fromS("cursor"));
    when(ddb.scan(any(ScanRequest.class))).thenReturn(
        ScanResponse.builder().lastEvaluatedKey(cursor).build(),
        ScanResponse.builder().items(List.of(stock("p#BLACK#M"), stock("p#BLACK#L"))).build());
    adapter.deleteFailedFileDraft("p", "upload");
    var scans = ArgumentCaptor.forClass(ScanRequest.class); verify(ddb, times(2)).scan(scans.capture());
    assertEquals(cursor, scans.getAllValues().get(1).exclusiveStartKey());
    assertEquals("p", scans.getValue().expressionAttributeValues().get(":product").s());
    assertEquals("upload", scans.getValue().expressionAttributeValues().get(":source").s());
    assertTrue(scans.getValue().consistentRead());
    assertEquals("productId = :product AND sourceOutboxId = :source", scans.getValue().filterExpression());
    var deletes = ArgumentCaptor.forClass(DeleteItemRequest.class); verify(ddb, times(2)).deleteItem(deletes.capture());
    assertEquals(List.of("p#BLACK#M", "p#BLACK#L"), deletes.getAllValues().stream()
        .map(request -> request.key().get("id").s()).toList());
    assertTrue(deletes.getValue().conditionExpression().contains("reservedQty = :zero"));
    assertEquals("upload", deletes.getValue().expressionAttributeValues().get(":source").s());
  }

  @Test void deletionFailureRemainsVisibleForCompensationRetry() {
    when(ddb.scan(any(ScanRequest.class))).thenReturn(ScanResponse.builder().items(stock("p#BLACK#M")).build());
    when(ddb.deleteItem(any(DeleteItemRequest.class))).thenThrow(DynamoDbException.builder().message("outage").build());
    assertThrows(DynamoDbException.class, () -> adapter.deleteFailedFileDraft("p", "upload"));
  }

  @Test void repeatedDeletionOfMissingStocksSucceeds() {
    when(ddb.scan(any(ScanRequest.class))).thenReturn(ScanResponse.builder().build());
    assertDoesNotThrow(() -> adapter.deleteFailedFileDraft("p", "upload"));
    verify(ddb, never()).deleteItem(any(DeleteItemRequest.class));
  }

  @Test void newStocksRecordCreatingUploadAndRejectAnotherUploadWithSameKey() {
    adapter.create(CreateInventoryCommand.forFileWorkflow("p", "BLACK", "M", 3, "original"), Instant.now());
    var put = ArgumentCaptor.forClass(PutItemRequest.class); verify(ddb).putItem(put.capture());
    assertEquals("original", put.getValue().item().get("sourceOutboxId").s());
    when(ddb.putItem(any(PutItemRequest.class))).thenThrow(ConditionalCheckFailedException.builder().build());
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(put.getValue().item()).build());
    assertThrows(IllegalStateException.class, () -> adapter.create(
        CreateInventoryCommand.forFileWorkflow("p", "BLACK", "M", 3, "other"), Instant.now()));
  }
  private static Map<String, AttributeValue> stock(String id) {
    return Map.of("id", AttributeValue.fromS(id));
  }
}
