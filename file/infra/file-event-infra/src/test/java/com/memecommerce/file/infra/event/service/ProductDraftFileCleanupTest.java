package com.memecommerce.file.infra.event.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.file.infra.event.repository.FileEventAdapterV1;
import com.memecommerce.file.infra.outbox.repository.FileOutboxRepositoryImplV1;
import com.memecommerce.file.infra.repository.FileRepositoryImplV1;
import com.memecommerce.file.infra.validator.FileValidator;
import com.memecommerce.file.port.event.usecase.result.FileOutboxWorkflowResult;
import com.memecommerce.file.port.usecase.result.GetFileOutboxResult;
import com.memecommerce.platform.aws.s3.S3ObjectStorage;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

class ProductDraftFileCleanupTest {
  private final DynamoDbClient ddb = mock(DynamoDbClient.class);
  private final S3Client s3 = mock(S3Client.class);
  private final FileOutboxRepositoryImplV1 outboxes = mock(FileOutboxRepositoryImplV1.class);
  private final FileEventAdapterV1 adapter =
      new FileEventAdapterV1(
          ddb, "files", new FileRepositoryImplV1(ddb, "files", new FileValidator()), outboxes);
  private final FileOutboxProcessorServiceImplV1 service =
      new FileOutboxProcessorServiceImplV1(
          adapter, null, "queue", new S3ObjectStorage(s3), "private-bucket", "public-bucket", null);
  private final List<String> keys =
      List.of("public/products/p/main", "private/certs/users/seller/proof");
  private final FileOutboxWorkflowResult workflow =
      FileOutboxWorkflowResult.builder()
          .id("PRODUCT_CLEANUP#upload")
          .eventType("PRODUCT_DRAFT_CLEANUP")
          .userSub("seller")
          .expectedObjectKeys(keys)
          .build();

  @Test
  void deletesActualS3ObjectsAndFileTableRowsWithDeterministicKeys() {
    stored();
    when(ddb.batchWriteItem(any(BatchWriteItemRequest.class)))
        .thenReturn(BatchWriteItemResponse.builder().build());
    service.cleanupWorkflowFiles(workflow);
    var deletes = ArgumentCaptor.forClass(DeleteObjectRequest.class);
    verify(s3, times(2)).deleteObject(deletes.capture());
    assertEquals(
        List.of("public-bucket", "private-bucket"),
        deletes.getAllValues().stream().map(DeleteObjectRequest::bucket).toList());
    assertEquals(keys, deletes.getAllValues().stream().map(DeleteObjectRequest::key).toList());
    var batch = ArgumentCaptor.forClass(BatchWriteItemRequest.class);
    verify(ddb).batchWriteItem(batch.capture());
    var rows = batch.getValue().requestItems().get("files");
    assertEquals(2, rows.size());
    assertEquals(
        keys.stream().map(FileEventAdapterV1::productDraftFileId).toList(),
        rows.stream().map(row -> row.deleteRequest().key().get("fileId").s()).toList());
    assertTrue(
        rows.stream()
            .allMatch(row -> "seller".equals(row.deleteRequest().key().get("userSub").s())));
  }

  @Test
  void s3FailurePreventsMetadataDeletionAndAllowsRetry() {
    when(s3.deleteObject(any(DeleteObjectRequest.class)))
        .thenThrow(S3Exception.builder().message("outage").build());
    GlobalCustomException failure =
        assertThrows(GlobalCustomException.class, () -> service.cleanupWorkflowFiles(workflow));
    assertEquals(502, failure.getHttpStatus());
    assertEquals(GlobalExceptionCode.S3_OPERATION_FAILED.getErrorCode(), failure.getErrorCode());
    assertInstanceOf(S3Exception.class, failure.getCause());
    verify(ddb, never()).batchWriteItem(any(BatchWriteItemRequest.class));

    stored();
    when(s3.deleteObject(any(DeleteObjectRequest.class)))
        .thenReturn(DeleteObjectResponse.builder().build());
    when(ddb.batchWriteItem(any(BatchWriteItemRequest.class)))
        .thenReturn(BatchWriteItemResponse.builder().build());
    assertDoesNotThrow(() -> service.cleanupWorkflowFiles(workflow));
    verify(ddb).batchWriteItem(any(BatchWriteItemRequest.class));
  }

  @Test
  void unprocessedMetadataDeletesFailAndSucceedOnNextCleanupAttempt() {
    stored();
    when(ddb.batchWriteItem(any(BatchWriteItemRequest.class)))
        .thenAnswer(
            call -> {
              BatchWriteItemRequest request = call.getArgument(0);
              return BatchWriteItemResponse.builder()
                  .unprocessedItems(request.requestItems())
                  .build();
            });
    assertThrows(RuntimeException.class, () -> service.cleanupWorkflowFiles(workflow));
    verify(ddb, times(4)).batchWriteItem(any(BatchWriteItemRequest.class));
    when(ddb.batchWriteItem(any(BatchWriteItemRequest.class)))
        .thenReturn(BatchWriteItemResponse.builder().build());
    assertDoesNotThrow(() -> service.cleanupWorkflowFiles(workflow));
    verify(s3, times(4)).deleteObject(any(DeleteObjectRequest.class));
  }

  @Test
  void protectedObjectMetadataAndS3ObjectAreBothPreserved() {
    stored();
    when(ddb.batchWriteItem(any(BatchWriteItemRequest.class)))
        .thenReturn(BatchWriteItemResponse.builder().build());
    service.cleanupWorkflowFiles(
        workflow.toBuilder().expectedObjectKeys(List.of(keys.get(1))).build());
    var deletes = ArgumentCaptor.forClass(DeleteObjectRequest.class);
    verify(s3).deleteObject(deletes.capture());
    assertEquals(keys.get(1), deletes.getValue().key());
    var batch = ArgumentCaptor.forClass(BatchWriteItemRequest.class);
    verify(ddb).batchWriteItem(batch.capture());
    var rows = batch.getValue().requestItems().get("files");
    assertEquals(1, rows.size());
    assertEquals(
        FileEventAdapterV1.productDraftFileId(keys.get(1)),
        rows.get(0).deleteRequest().key().get("fileId").s());
  }

  @Test
  void fifthProductFailureSchedulesAtomicFullCleanup() {
    var source =
        FileOutboxWorkflowResult.builder()
            .id("upload")
            .eventType("PRODUCT_DRAFT_CREATE")
            .userSub("seller")
            .workflowPayload("{\"productId\":\"p\"}")
            .expectedObjectKeys(keys)
            .attempts(4)
            .build();
    service.failWorkflow(source, new IllegalStateException("product failed"));
    var cleanup =
        ArgumentCaptor.forClass(com.memecommerce.file.infra.outbox.entity.FileOutbox.class);
    verify(outboxes).markTerminalAndCreateCleanup(eq("upload"), cleanup.capture());
    assertEquals("PRODUCT_CLEANUP#upload", cleanup.getValue().getId());
    assertEquals("PRODUCT_DRAFT_CLEANUP", cleanup.getValue().getEventType().name());
    assertEquals(source.getWorkflowPayload(), cleanup.getValue().getWorkflowPayload());
    assertEquals(2, cleanup.getValue().getTargets().size());
    verifyNoInteractions(s3);
  }

  @Test
  void cleanupFailureBeyondFiveAttemptsRemainsRetryable() {
    var cleanup =
        FileOutboxWorkflowResult.builder()
            .id(workflow.getId())
            .eventType("PRODUCT_DRAFT_CLEANUP")
            .attempts(10)
            .build();
    service.failWorkflow(cleanup, new IllegalStateException("outage"));
    verify(outboxes).markFailedIfProcessing(workflow.getId(), 11, "outage");
    verify(outboxes, never()).markTerminalFailedIfProcessing(anyString());
  }

  @Test
  void failureToScheduleCleanupKeepsOriginalWorkflowRetryable() {
    doThrow(new IllegalStateException("transaction unavailable"))
        .when(outboxes)
        .markTerminalAndCreateCleanup(anyString(), any());
    var source =
        FileOutboxWorkflowResult.builder()
            .id("upload")
            .eventType("PRODUCT_DRAFT_CREATE")
            .userSub("seller")
            .workflowPayload("{}")
            .expectedObjectKeys(keys)
            .attempts(4)
            .build();
    assertThrows(
        IllegalStateException.class,
        () -> service.failWorkflow(source, new IllegalStateException("failed")));
    verify(outboxes).markFailedIfProcessing("upload", 5, "transaction unavailable");
  }

  private void stored() {
    when(outboxes.getOrEmpty(workflow.getId()))
        .thenReturn(
            Optional.of(
                GetFileOutboxResult.builder()
                    .id(workflow.getId())
                    .userSub("seller")
                    .expectedObjectKeys(keys)
                    .targets(
                        keys.stream()
                            .map(
                                key ->
                                    GetFileOutboxResult.Target.of(
                                        "seller", FileEventAdapterV1.productDraftFileId(key)))
                            .toList())
                    .build()));
  }
}
