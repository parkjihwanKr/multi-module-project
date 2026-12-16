package com.memecommerce.user.infra.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.user.domain.entity.UserWithdrawalArchiveSnapshot;
import com.memecommerce.user.infra.repository.UserWithdrawalArchiveS3AdapterV1;
import com.memecommerce.user.infra.repository.UserWithdrawalDdbAdapterV1;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.CancellationReason;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

class UserWithdrawalArchiveServiceTest {
  private static final String SUB = "synthetic-test-user";
  private static final Instant NOW = Instant.parse("2026-12-14T00:00:00Z");
  private static final long WITHDRAWN_MILLIS = Instant.parse("2026-12-07T00:00:00Z").toEpochMilli();
  private static final AttributeValue WITHDRAWN_AT = AttributeValue.fromN(Long.toString(WITHDRAWN_MILLIS));
  private static final UserWithdrawalArchiveSnapshot ARCHIVE =
      new UserWithdrawalArchiveSnapshot(1, SUB, "user-id", "public-id", "KAKAO", "ROLE_USER", 100L, WITHDRAWN_MILLIS);

  @Test
  void writesArchiveBeforeUpdatingTheJob() {
    var jobs = readyJob();
    var storage = mock(UserWithdrawalArchiveS3AdapterV1.class);
    when(storage.putArchive(ARCHIVE)).thenReturn("withdrawals/v1/key.json");
    when(jobs.markArchived(SUB, WITHDRAWN_AT, "withdrawals/v1/key.json", NOW)).thenReturn(true);

    new UserWithdrawalArchiveServiceImplV1(jobs, storage).archiveReadyWithdrawals(NOW);

    var calls = inOrder(storage, jobs);
    calls.verify(storage).putArchive(ARCHIVE);
    calls.verify(jobs).markArchived(SUB, WITHDRAWN_AT, "withdrawals/v1/key.json", NOW);
  }

  @Test
  void leavesJobReadyWhenS3WriteFails() {
    var jobs = readyJob();
    var storage = mock(UserWithdrawalArchiveS3AdapterV1.class);
    when(storage.putArchive(ARCHIVE)).thenThrow(S3Exception.builder().statusCode(503).build());

    var service = new UserWithdrawalArchiveServiceImplV1(jobs, storage);
    assertThrows(IllegalStateException.class, () -> service.archiveReadyWithdrawals(NOW));

    verify(jobs, never()).markArchived(any(), any(), any(), any());
  }

  @Test
  void skipsStorageWhenTheWithdrawalSnapshotHasChanged() {
    var withdrawalDdbAdapter = readyJob();
    var archiveS3Adapter = mock(UserWithdrawalArchiveS3AdapterV1.class);
    when(withdrawalDdbAdapter.getArchiveSnapshot(SUB, WITHDRAWN_AT, NOW))
        .thenReturn(Optional.empty());

    var service = new UserWithdrawalArchiveServiceImplV1(withdrawalDdbAdapter, archiveS3Adapter);

    assertThrows(IllegalStateException.class, () -> service.archiveReadyWithdrawals(NOW));
    verifyNoInteractions(archiveS3Adapter);
    verify(withdrawalDdbAdapter, never()).markArchived(any(), any(), any(), any());
  }

  @Test
  void continuesFromTheNextPageAfterAWriteFailure() {
    var withdrawalDdbAdapter = readyJob();
    var archiveS3Adapter = mock(UserWithdrawalArchiveS3AdapterV1.class);
    var cursor = Map.of("sub", AttributeValue.fromS(SUB));
    var otherJob = Map.of("sub", AttributeValue.fromS("other-user"), "withdrawnAt", WITHDRAWN_AT);
    var otherArchive = new UserWithdrawalArchiveSnapshot(
        1, "other-user", "other-id", "other-public-id", "KAKAO", "ROLE_USER", 100L, WITHDRAWN_MILLIS);
    when(withdrawalDdbAdapter.queryReady(Map.of())).thenReturn(QueryResponse.builder()
        .items(Map.of("sub", AttributeValue.fromS(SUB), "withdrawnAt", WITHDRAWN_AT))
        .lastEvaluatedKey(cursor)
        .build());
    when(withdrawalDdbAdapter.queryReady(cursor)).thenReturn(QueryResponse.builder().items(otherJob).build());
    when(withdrawalDdbAdapter.getArchiveSnapshot("other-user", WITHDRAWN_AT, NOW))
        .thenReturn(Optional.of(otherArchive));
    when(archiveS3Adapter.putArchive(ARCHIVE)).thenThrow(S3Exception.builder().statusCode(503).build());
    when(archiveS3Adapter.putArchive(otherArchive)).thenReturn("withdrawals/v1/other.json");

    var service = new UserWithdrawalArchiveServiceImplV1(withdrawalDdbAdapter, archiveS3Adapter);

    assertThrows(IllegalStateException.class, () -> service.archiveReadyWithdrawals(NOW));
    verify(withdrawalDdbAdapter).markArchived("other-user", WITHDRAWN_AT, "withdrawals/v1/other.json", NOW);
    verify(withdrawalDdbAdapter, never()).markArchived(eq(SUB), any(), any(), any());
  }

  @Test
  void acceptsAConcurrentArchiveButPropagatesDynamoDbThroughputErrors() {
    var dynamoDb = mock(DynamoDbClient.class);
    var withdrawalDdbAdapter = new UserWithdrawalDdbAdapterV1(dynamoDb, "users", "jobs");
    doThrow(TransactionCanceledException.builder().cancellationReasons(
        CancellationReason.builder().code("None").build(),
        CancellationReason.builder().code("ConditionalCheckFailed").build()).build(),
        TransactionCanceledException.builder().cancellationReasons(
            CancellationReason.builder().code("ProvisionedThroughputExceeded").build()).build())
        .when(dynamoDb).transactWriteItems(any(TransactWriteItemsRequest.class));

    assertFalse(withdrawalDdbAdapter.markArchived(SUB, WITHDRAWN_AT, "withdrawals/v1/key.json", NOW));
    assertThrows(TransactionCanceledException.class,
        () -> withdrawalDdbAdapter.markArchived(SUB, WITHDRAWN_AT, "withdrawals/v1/key.json", NOW));
  }

  @Test
  void retryAcceptsOnlyTheSameExistingArchive() throws Exception {
    var s3 = mock(S3Client.class);
    var mapper = JsonMapperFactory.defaultMapper();
    var storage = new UserWithdrawalArchiveS3AdapterV1(s3, mapper, "archive-bucket");
    var existing = GetObjectResponse.builder().build();
    when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
        .thenThrow(S3Exception.builder().statusCode(412).build());
    when(s3.getObjectAsBytes(any(GetObjectRequest.class)))
        .thenReturn(ResponseBytes.fromByteArray(existing, mapper.writeValueAsBytes(ARCHIVE)))
        .thenReturn(ResponseBytes.fromByteArray(existing, new byte[] {1}));

    var key = storage.putArchive(ARCHIVE);

    var upload = ArgumentCaptor.forClass(PutObjectRequest.class);
    verify(s3).putObject(upload.capture(), any(RequestBody.class));
    assertTrue(key.startsWith("withdrawals/v1/"));
    assertFalse(key.contains(SUB));
    assertEquals("*", upload.getValue().ifNoneMatch());
    assertEquals(key, upload.getValue().key());
    assertEquals(
        "withdrawals/v1/37fabe7ab2857c9f0bdfe9c5fd7c25b2a35b43bf1057327782e816fe3345c9c3/"
            + WITHDRAWN_MILLIS + ".json",
        key);
    assertThrows(IllegalStateException.class, () -> storage.putArchive(ARCHIVE));
  }

  @Test
  void readsEligibleProfileAndKeepsFinalDeletionStateSeparate() {
    var ddb = mock(DynamoDbClient.class);
    var jobs = new UserWithdrawalDdbAdapterV1(ddb, "users", "jobs");
    var item = Map.of(
        "deleted", AttributeValue.fromBool(true), "withdrawalState", AttributeValue.fromS("FINALIZING"),
        "updatedAt", WITHDRAWN_AT, "id", AttributeValue.fromS("user-id"),
        "pubId", AttributeValue.fromS("public-id"), "providerName", AttributeValue.fromS("KAKAO"),
        "role", AttributeValue.fromS("ROLE_USER"), "createdAt", AttributeValue.fromN("100"));
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(item).build());

    assertEquals(Optional.empty(), jobs.getArchiveSnapshot(SUB, WITHDRAWN_AT, NOW.minusMillis(1)));
    assertEquals(Optional.of(ARCHIVE), jobs.getArchiveSnapshot(SUB, WITHDRAWN_AT, NOW));
    assertTrue(jobs.markArchived(SUB, WITHDRAWN_AT, "withdrawals/v1/key.json", NOW));

    var transaction = ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(transaction.capture());
    var changes = transaction.getValue().transactItems();
    assertEquals("FINALIZING", changes.get(0).conditionCheck().expressionAttributeValues().get(":finalizing").s());
    assertEquals("READY", changes.get(1).update().expressionAttributeValues().get(":ready").s());
    assertEquals("ARCHIVED", changes.get(1).update().expressionAttributeValues().get(":archived").s());
  }

  private static UserWithdrawalDdbAdapterV1 readyJob() {
    var jobs = mock(UserWithdrawalDdbAdapterV1.class);
    var job = Map.of("sub", AttributeValue.fromS(SUB), "withdrawnAt", WITHDRAWN_AT);
    when(jobs.queryReady(Map.of())).thenReturn(QueryResponse.builder().items(job).build());
    when(jobs.getArchiveSnapshot(SUB, WITHDRAWN_AT, NOW)).thenReturn(Optional.of(ARCHIVE));
    return jobs;
  }
}
