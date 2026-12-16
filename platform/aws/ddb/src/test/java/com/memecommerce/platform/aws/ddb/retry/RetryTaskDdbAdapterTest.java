package com.memecommerce.platform.aws.ddb.retry;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import com.memecommerce.common.contract.retry.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

class RetryTaskDdbAdapterTest {
  private final Instant now = Instant.parse("2026-10-12T00:00:00Z");
  private final DynamoDbClient ddb = mock(DynamoDbClient.class);
  private final RetryTaskDdbAdapter adapter = new RetryTaskDdbAdapter(ddb, "retry", Clock.fixed(now, ZoneOffset.UTC), 8);

  @Test void crashLeaseIsReclaimedWithNewTokenAndRecordedAttempt() {
    given("PROCESSING", 2, now.minusSeconds(1));
    RetryTask task = adapter.claim("task");
    assertEquals(3, task.getRetryState().getAttemptCount());
    assertEquals("LEASE_EXPIRED", task.getRetryState().getLastErrorCode());
    assertNotEquals("old-owner", task.getRetryState().getLeaseToken());
    assertEquals(now.plusSeconds(120), task.getRetryState().getLeaseUntil());
  }

  @Test void ineligibleRetryRemainsUnacknowledgedAndProvidesPersistedDelay() {
    Instant next = now.plusSeconds(50);
    given("RETRY_WAIT", 2, next);
    when(ddb.updateItem(any(UpdateItemRequest.class))).thenThrow(ConditionalCheckFailedException.builder().build());
    assertEquals(next, assertThrows(RetryDeferredException.class, () -> adapter.claim("task")).getNextRetryAt());
  }

  @Test void failureAndIndexMembershipAreSavedInOneAtomicWrite() {
    RetryTask task = task("PROCESSING", 2);
    Instant next = adapter.failed(task, "TEMPORARY_FAILURE", "실패", true);
    assertFalse(next.isBefore(now));
    assertFalse(next.isAfter(now.plusSeconds(10)));
    var update = ArgumentCaptor.forClass(UpdateItemRequest.class);
    verify(ddb, times(1)).updateItem(update.capture());
    assertEquals("RETRY_WAIT", update.getValue().expressionAttributeValues().get(":next").s());
    assertEquals("old-owner", update.getValue().expressionAttributeValues().get(":token").s());
    assertTrue(update.getValue().expressionAttributeValues().containsKey(":partition"));
  }

  @Test void terminalFailureRemovesRecoveryIndexAndPreservesError() {
    adapter.failed(task("PROCESSING", 8), "RETRY_EXHAUSTED", "실패", true);
    var update = ArgumentCaptor.forClass(UpdateItemRequest.class);
    verify(ddb).updateItem(update.capture());
    assertEquals("FAILED", update.getValue().expressionAttributeValues().get(":next").s());
    assertEquals("RETRY_EXHAUSTED", update.getValue().expressionAttributeValues().get(":code").s());
    assertTrue(update.getValue().updateExpression().contains("REMOVE retryPartition"));
  }

  @Test void staleOwnerCannotFinishAnotherExecution() {
    when(ddb.updateItem(any(UpdateItemRequest.class))).thenThrow(ConditionalCheckFailedException.builder().build());
    assertThrows(ConditionalCheckFailedException.class, () -> adapter.done(task("PROCESSING", 2)));
  }

  private RetryTask task(String status, int attempts) {
    return RetryTask.of("task", "PAYMENT_CONSUME", "payload", RetryState.of(status, attempts, now.minusSeconds(10),
        now, "", "", now.plusSeconds(120), "old-owner", now.plusSeconds(86400)));
  }
  private void given(String status, int attempts, Instant next) {
    Map<String, AttributeValue> item = new HashMap<>();
    Map.of("id", "task", "stage", "PAYMENT_CONSUME", "payload", "payload", "status", status,
        "lastErrorCode", "", "lastErrorMessage", "", "leaseToken", "old-owner")
        .forEach((k,v) -> item.put(k, AttributeValue.fromS(v)));
    Map.of("attemptCount", (long) attempts, "lastAttemptAt", now.minusSeconds(130).toEpochMilli(),
        "nextRetryAt", next.toEpochMilli(), "leaseUntil", next.toEpochMilli(), "retryDeadlineAt", now.plusSeconds(86400).toEpochMilli())
        .forEach((k,v) -> item.put(k, AttributeValue.fromN(v.toString())));
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(item).build());
  }
}
