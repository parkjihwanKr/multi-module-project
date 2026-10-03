package com.memecommerce.product.infra.export.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.infra.export.validator.ProductOutboundValidator;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

class ProductFailedDraftCleanupTest {
  private final DynamoDbClient ddb = mock(DynamoDbClient.class);
  private final ProductSnapshotDdbOutboundAdapterImplV1 adapter =
      new ProductSnapshotDdbOutboundAdapterImplV1(
          ddb, "products", "inventory", "catalog-outbox", new ProductOutboundValidator());
  private final Instant now = Instant.parse("2026-10-02T00:00:00Z");

  @Test
  void removesCommittedDraftNameReservationSummaryAndCreationEventAtomically() {
    when(ddb.getItem(any(GetItemRequest.class)))
        .thenReturn(GetItemResponse.builder().item(draft("upload", "REVIEW_PENDING")).build());
    adapter.deleteFailedFileDraft("p", "upload", now);
    var tx = ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(tx.capture());
    var writes = tx.getValue().transactItems();
    assertEquals(4, writes.size());
    assertEquals("p", writes.get(0).delete().key().get("id").s());
    assertEquals("upload", writes.get(0).delete().expressionAttributeValues().get(":source").s());
    assertTrue(writes.get(0).delete().conditionExpression().contains("ver = :ver"));
    assertTrue(writes.get(1).delete().key().get("id").s().endsWith("sample product"));
    assertEquals("PRODUCT_SUMMARY#seller", writes.get(2).update().key().get("id").s());
    assertEquals("-1", writes.get(2).update().expressionAttributeValues().get(":minus").n());
    assertEquals("catalog-outbox", writes.get(3).delete().tableName());
    assertEquals("PRODUCT_DRAFT#upload", writes.get(3).delete().key().get("id").s());
    var get = ArgumentCaptor.forClass(GetItemRequest.class);
    verify(ddb).getItem(get.capture());
    assertTrue(get.getValue().consistentRead());
  }

  @Test
  void retryAfterDeletionDoesNotDecrementSummaryAgain() {
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().build());
    adapter.deleteFailedFileDraft("p", "upload", now);
    verify(ddb, never()).transactWriteItems(any(TransactWriteItemsRequest.class));
  }

  @Test
  void conflictingUploadCannotDeleteExistingProduct() {
    when(ddb.getItem(any(GetItemRequest.class)))
        .thenReturn(
            GetItemResponse.builder().item(draft("original-upload", "REVIEW_PENDING")).build());
    adapter.deleteFailedFileDraft("p", "failed-upload", now);
    verify(ddb, never()).transactWriteItems(any(TransactWriteItemsRequest.class));
  }

  @Test
  void approvedProductIsProtectedFromCleanup() {
    when(ddb.getItem(any(GetItemRequest.class)))
        .thenReturn(GetItemResponse.builder().item(draft("upload", "ON_SALE")).build());
    assertThrows(
        ProductCustomException.class, () -> adapter.deleteFailedFileDraft("p", "upload", now));
    verify(ddb, never()).transactWriteItems(any(TransactWriteItemsRequest.class));
  }

  @Test
  void conflictingLegacyProductReturnsAllReferencedAssetsToProtect() {
    var item = new java.util.HashMap<>(draft("original-upload", "REVIEW_PENDING"));
    item.remove("sourceOutboxId");
    item.put("coverImageKey", AttributeValue.fromS("public/cover"));
    item.put("thumbnailProductImageKey", AttributeValue.fromS("public/thumbnail"));
    item.put(
        "imageKeyList",
        AttributeValue.fromL(java.util.List.of(AttributeValue.fromS("public/detail"))));
    item.put(
        "certificateKeyList",
        AttributeValue.fromL(java.util.List.of(AttributeValue.fromS("private/proof"))));
    when(ddb.getItem(any(GetItemRequest.class)))
        .thenReturn(GetItemResponse.builder().item(item).build());
    assertEquals(
        java.util.List.of("public/cover", "public/thumbnail", "public/detail", "private/proof"),
        adapter.deleteFailedFileDraft("p", "failed-upload", now));
    verify(ddb, never()).transactWriteItems(any(TransactWriteItemsRequest.class));
  }

  private static Map<String, AttributeValue> draft(String source, String status) {
    return Map.of(
        "id",
        AttributeValue.fromS("p"),
        "sourceOutboxId",
        AttributeValue.fromS(source),
        "status",
        AttributeValue.fromS(status),
        "ver",
        AttributeValue.fromN("1"),
        "userSub",
        AttributeValue.fromS("seller"),
        "name",
        AttributeValue.fromS(" Sample  Product "),
        "draftCatalogOutboxId",
        AttributeValue.fromS("PRODUCT_DRAFT#upload"));
  }
}
