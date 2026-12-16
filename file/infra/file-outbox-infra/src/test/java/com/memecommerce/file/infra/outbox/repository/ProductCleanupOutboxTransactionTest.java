package com.memecommerce.file.infra.outbox.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.memecommerce.file.infra.outbox.entity.*;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

class ProductCleanupOutboxTransactionTest {
  private final DynamoDbClient ddb = mock(DynamoDbClient.class);
  private final FileOutboxRepositoryImplV1 repository =
      new FileOutboxRepositoryImplV1(ddb, "file-outbox");

  @Test
  void terminalFailureAndCleanupInsertAreOneConditionalTransaction() {
    repository.markTerminalAndCreateCleanup("upload", cleanup());
    var tx = ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(tx.capture());
    var writes = tx.getValue().transactItems();
    assertEquals(2, writes.size());
    assertEquals("upload", writes.get(0).update().key().get("id").s());
    assertEquals(
        "TERMINAL_FAILED", writes.get(0).update().expressionAttributeValues().get(":terminal").s());
    assertEquals("#status = :processing", writes.get(0).update().conditionExpression());
    assertEquals("PRODUCT_CLEANUP#upload", writes.get(1).put().item().get("id").s());
    assertEquals("PRODUCT_DRAFT_CLEANUP", writes.get(1).put().item().get("eventType").s());
    assertEquals("attribute_not_exists(id)", writes.get(1).put().conditionExpression());
  }

  @Test
  void alreadyScheduledCleanupIsIdempotent() {
    when(ddb.transactWriteItems(any(TransactWriteItemsRequest.class)))
        .thenThrow(
            TransactionCanceledException.builder()
                .cancellationReasons(
                    CancellationReason.builder().code("ConditionalCheckFailed").build(),
                    CancellationReason.builder().code("None").build())
                .build());
    assertDoesNotThrow(() -> repository.markTerminalAndCreateCleanup("upload", cleanup()));
  }

  @Test
  void transactionalInfrastructureFailureIsNotSwallowed() {
    when(ddb.transactWriteItems(any(TransactWriteItemsRequest.class)))
        .thenThrow(
            TransactionCanceledException.builder()
                .cancellationReasons(
                    CancellationReason.builder().code("ProvisionedThroughputExceeded").build())
                .build());
    assertThrows(
        TransactionCanceledException.class,
        () -> repository.markTerminalAndCreateCleanup("upload", cleanup()));
  }

  @Test
  void expiredProcessingCanBeReclaimedAfterLambdaCrash() {
    assertTrue(repository.markProcessingIfClaimable("upload"));
    var update = ArgumentCaptor.forClass(UpdateItemRequest.class);
    verify(ddb).updateItem(update.capture());
    assertTrue(update.getValue().conditionExpression().contains("processingAt < :expired"));
    var values = update.getValue().expressionAttributeValues();
    assertEquals(
        120000,
        Long.parseLong(values.get(":now").n()) - Long.parseLong(values.get(":expired").n()));
  }

  private static FileOutbox cleanup() {
    return FileOutbox.builder()
        .id("PRODUCT_CLEANUP#upload")
        .eventType(FileOutboxEventType.PRODUCT_DRAFT_CLEANUP)
        .workflowPayload("{\"productId\":\"p\"}")
        .status(FileOutboxStatus.PENDING)
        .userSub("seller")
        .expectedObjectKeys(List.of("public/image"))
        .targets(List.of())
        .reason(FileOutboxReason.PRODUCT_CREATE_FAILED)
        .createdAt(Instant.now())
        .attempts(0L)
        .build();
  }
}
