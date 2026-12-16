package com.memecommerce.file.app.event;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.file.app.event.converter.FileOutboxWorkflowPayloadConverter;
import com.memecommerce.file.contract.event.FileOutboxQueueMessage;
import com.memecommerce.file.port.event.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.event.usecase.result.FileOutboxWorkflowResult;
import com.memecommerce.inventory.port.export.service.InventoryCommandOutboundPortV1;
import com.memecommerce.product.port.export.service.ProductCommandOutboundPortV1;
import java.time.Clock;
import java.util.*;
import org.junit.jupiter.api.Test;

class ProductDraftFailureStagesTest {
  private final FileOutboxProcessorServiceV1 processor = mock(FileOutboxProcessorServiceV1.class);
  private final ProductCommandOutboundPortV1 product = mock(ProductCommandOutboundPortV1.class);
  private final InventoryCommandOutboundPortV1 inventory =
      mock(InventoryCommandOutboundPortV1.class);
  private final ObjectMapper json = new ObjectMapper();
  private final FileOutboxWorkflowResult outbox =
      FileOutboxWorkflowResult.builder()
          .id("outbox")
          .userSub("seller")
          .expectedObjectKeys(List.of())
          .build();

  @Test
  void incompleteUploadFailsBeforeMetadataAndStockWrites() throws Exception {
    doThrow(new IllegalStateException("missing upload"))
        .when(processor)
        .requireExpectedObjectsUploaded(outbox);
    fail();
    verifyNoInteractions(product, inventory);
    verify(processor, never()).createProductDraftFiles(any());
  }

  @Test
  void productValidationRunsBeforeFileMetadataAndStockWrites() throws Exception {
    doThrow(new IllegalArgumentException("invalid category")).when(product).validateDraft(any());
    fail();
    verifyNoInteractions(inventory);
    verify(processor, never()).createProductDraftFiles(any());
  }

  @Test
  void metadataFailurePreventsInventoryCreation() throws Exception {
    doThrow(new IllegalStateException("metadata failed"))
        .when(processor)
        .createProductDraftFiles(any());
    fail();
    verifyNoInteractions(inventory);
    verify(product, never()).createDraft(any());
  }

  @Test
  void partialInventoryFailureDoesNotCreateProductAndLeavesWorkflowRetryable() throws Exception {
    when(inventory.create(any()))
        .thenReturn(null)
        .thenThrow(new IllegalStateException("second option failed"));
    fail();
    verify(inventory, times(2)).create(any());
    verify(product, never()).createDraft(any());
  }

  @Test
  void productFailureAfterInventoryCreationIsRecordedForRetry() throws Exception {
    when(product.createDraft(any())).thenThrow(new IllegalStateException("product failed"));
    fail();
    verify(inventory, times(2)).create(any());
    verify(processor).createProductDraftFiles(any());
  }

  @Test
  void unclaimedOrCompletedWorkflowDoesNotWriteAnything() throws Exception {
    when(processor.claimWorkflow("outbox")).thenReturn(Optional.empty());
    service().consumeFileOutbox(message());
    verifyNoInteractions(product, inventory);
  }

  private void fail() throws Exception {
    when(processor.claimWorkflow("outbox")).thenReturn(Optional.of(outbox));
    assertThrows(RuntimeException.class, () -> service().consumeFileOutbox(message()));
    verify(processor).failWorkflow(eq(outbox), any());
    verify(processor, never()).completeWorkflow(any());
  }

  private FileEventApplicationServiceImplV1 service() {
    return new FileEventApplicationServiceImplV1(
        processor,
        new FileOutboxWorkflowPayloadConverter(json, Clock.systemUTC()),
        () -> product,
        () -> null,
        null,
        null,
        null,
        null,
        null,
        null,
        () -> inventory);
  }

  private FileOutboxQueueMessage message() throws Exception {
    var payload = new LinkedHashMap<String, Object>();
    payload.put("productId", "product-1");
    payload.put("userSub", "seller");
    payload.put("pubId", "pub");
    payload.put("nickname", "owner");
    payload.put("name", "상품");
    payload.put("category", "GOODS");
    payload.put("price", "1000");
    payload.put("quantity", 7);
    payload.put("color", List.of("BLACK"));
    payload.put("size", List.of("M", "L"));
    payload.put(
        "variants",
        List.of(
            Map.of("color", "BLACK", "size", "M", "quantity", 3),
            Map.of("color", "BLACK", "size", "L", "quantity", 4)));
    payload.put("tags", List.of("DAILY"));
    payload.put("saleStartAt", "2026-10-01T00:00:00Z");
    payload.put("saleEndAt", "2026-11-01T00:00:00Z");
    payload.put("imageKeyList", List.of("public/image.png"));
    payload.put("certificateKeyList", List.of());
    return FileOutboxQueueMessage.of(
        "outbox",
        null,
        "PRODUCT_DRAFT_CREATE",
        null,
        Map.of("workflowPayload", json.writeValueAsString(payload)));
  }
}
