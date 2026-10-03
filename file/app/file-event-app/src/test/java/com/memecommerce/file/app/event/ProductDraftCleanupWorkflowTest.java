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
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ProductDraftCleanupWorkflowTest {
  private final FileOutboxProcessorServiceV1 processor = mock(FileOutboxProcessorServiceV1.class);
  private final ProductCommandOutboundPortV1 product = mock(ProductCommandOutboundPortV1.class);
  private final InventoryCommandOutboundPortV1 inventory =
      mock(InventoryCommandOutboundPortV1.class);
  private final FileOutboxWorkflowResult outbox =
      FileOutboxWorkflowResult.builder()
          .id("PRODUCT_CLEANUP#upload")
          .eventType("PRODUCT_DRAFT_CLEANUP")
          .userSub("seller")
          .workflowPayload("{\"productId\":\"p\"}")
          .expectedObjectKeys(List.of("public/image"))
          .build();

  @Test
  void cleansCommittedProductStockAndFilesBeforeCompleting() {
    claim();
    service().consumeFileOutbox(message());
    var order = inOrder(product, inventory, processor);
    order.verify(product).deleteFailedFileDraft("p", "upload");
    order.verify(inventory).deleteFailedFileDraft("p", "upload");
    order.verify(processor).cleanupWorkflowFiles(outbox);
    order.verify(processor).completeWorkflow(outbox.getId());
  }

  @Test
  void retriesPartialCleanupWithoutCompletingFailedAttempt() {
    claim();
    doThrow(new IllegalStateException("outage"))
        .doNothing()
        .when(inventory)
        .deleteFailedFileDraft("p", "upload");
    assertThrows(IllegalStateException.class, () -> service().consumeFileOutbox(message()));
    verify(processor).failWorkflow(eq(outbox), any());
    verify(processor, never()).cleanupWorkflowFiles(any());
    verify(processor, never()).completeWorkflow(any());
    service().consumeFileOutbox(message());
    verify(product, times(2)).deleteFailedFileDraft("p", "upload");
    verify(processor).completeWorkflow(outbox.getId());
  }

  @Test
  void failedS3OrMetadataCleanupIsRetryable() {
    claim();
    doThrow(new IllegalStateException("S3 outage")).when(processor).cleanupWorkflowFiles(outbox);
    assertThrows(IllegalStateException.class, () -> service().consumeFileOutbox(message()));
    verify(processor).failWorkflow(eq(outbox), any());
    verify(processor, never()).completeWorkflow(any());
  }

  @Test
  void duplicateCompletedCleanupDoesNotDeleteAnything() {
    when(processor.claimWorkflow(outbox.getId())).thenReturn(Optional.empty());
    service().consumeFileOutbox(message());
    verifyNoInteractions(product, inventory);
    verify(processor, never()).cleanupWorkflowFiles(any());
  }

  @Test
  void malformedOriginalPayloadStillAllowsOrphanFilesToBeDeleted() {
    var invalid =
        FileOutboxWorkflowResult.builder()
            .id(outbox.getId())
            .eventType("PRODUCT_DRAFT_CLEANUP")
            .userSub("seller")
            .workflowPayload("invalid JSON")
            .expectedObjectKeys(List.of("public/image"))
            .build();
    when(processor.claimWorkflow(outbox.getId())).thenReturn(Optional.of(invalid));
    service().consumeFileOutbox(message());
    verifyNoInteractions(product, inventory);
    verify(processor).cleanupWorkflowFiles(invalid);
    verify(processor).completeWorkflow(outbox.getId());
  }

  @Test
  void protectingAnApprovedProductAlsoPreservesItsFilesAndStocks() {
    claim();
    doThrow(new IllegalStateException("approved product"))
        .when(product)
        .deleteFailedFileDraft("p", "upload");
    assertThrows(IllegalStateException.class, () -> service().consumeFileOutbox(message()));
    verifyNoInteractions(inventory);
    verify(processor, never()).cleanupWorkflowFiles(any());
    verify(processor, never()).completeWorkflow(any());
    verify(processor).failWorkflow(eq(outbox), any());
  }

  @Test
  void conflictingExistingProductAssetsAreExcludedFromFileCleanup() {
    var collision =
        outbox.toBuilder().expectedObjectKeys(List.of("public/existing", "public/orphan")).build();
    when(processor.claimWorkflow(outbox.getId())).thenReturn(Optional.of(collision));
    when(product.deleteFailedFileDraft("p", "upload")).thenReturn(List.of("public/existing"));
    service().consumeFileOutbox(message());
    var cleanup = org.mockito.ArgumentCaptor.forClass(FileOutboxWorkflowResult.class);
    verify(processor).cleanupWorkflowFiles(cleanup.capture());
    assertEquals(List.of("public/orphan"), cleanup.getValue().getExpectedObjectKeys());
    verify(inventory).deleteFailedFileDraft("p", "upload");
    verify(processor).completeWorkflow(outbox.getId());
  }

  private void claim() {
    when(processor.claimWorkflow(outbox.getId())).thenReturn(Optional.of(outbox));
  }

  private FileOutboxQueueMessage message() {
    return FileOutboxQueueMessage.of(
        outbox.getId(),
        null,
        "PRODUCT_DRAFT_CLEANUP",
        null,
        Map.of("productId", "untrusted-queue-value"));
  }

  private FileEventApplicationServiceImplV1 service() {
    return new FileEventApplicationServiceImplV1(
        processor,
        new FileOutboxWorkflowPayloadConverter(new ObjectMapper(), Clock.systemUTC()),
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
}
