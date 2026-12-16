package com.memecommerce.platform.aws.ddb.retry;

import com.memecommerce.common.contract.retry.RetryBackoff;
import com.memecommerce.common.contract.retry.RetryState;
import com.memecommerce.common.contract.retry.RetryTask;
import com.memecommerce.common.contract.retry.RetryDeferredException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

/** 단계별 재시도 작업을 조건부 선점하고 GSI로 만료 작업을 조회한다. */
public final class RetryTaskDdbAdapter {
  private final DynamoDbClient ddb;
  private final String table;
  private final Clock clock;
  private final Duration lease;
  private final int maxAttempts;

  public RetryTaskDdbAdapter(DynamoDbClient ddb, String table, Clock clock, int maxAttempts) {
    this.ddb = Objects.requireNonNull(ddb);
    this.table = Objects.requireNonNull(table);
    this.clock = Objects.requireNonNull(clock);
    if (maxAttempts < 1) throw new IllegalArgumentException("최대 시도 횟수는 1 이상이어야 합니다.");
    this.maxAttempts = maxAttempts;
    this.lease = Duration.ofSeconds(120);
  }

  public String tableName() { return table; }

  public Put initialPut(RetryTask task) {
    return Put.builder().tableName(table).item(item(task))
        .conditionExpression("attribute_not_exists(id)").build();
  }

  public RetryTask createIfAbsent(RetryTask task) {
    try {
      ddb.putItem(PutItemRequest.builder().tableName(table).item(item(task))
          .conditionExpression("attribute_not_exists(id)").build());
      return task;
    } catch (ConditionalCheckFailedException duplicate) {
      RetryTask existing = get(task.getId()).orElseThrow();
      if (!existing.getPayload().equals(task.getPayload()) || !existing.getStage().equals(task.getStage()))
        throw new IllegalArgumentException("같은 재시도 키로 다른 요청을 처리할 수 없습니다.");
      return existing;
    }
  }

  public Optional<RetryTask> get(String id) {
    Map<String, AttributeValue> item = ddb.getItem(GetItemRequest.builder().tableName(table)
        .key(key(id)).consistentRead(true).build()).item();
    return item.isEmpty() ? Optional.empty() : Optional.of(fromItem(item));
  }

  public RetryTask claim(String id) {
    RetryTask current = get(id).orElseThrow(() -> new IllegalStateException("재시도 작업이 없습니다."));
    RetryState state = current.getRetryState();
    if (state.isTerminal()) return current;
    Instant now = clock.instant();
    if (state.getAttemptCount() >= maxAttempts || !now.isBefore(state.getRetryDeadlineAt())) {
      // 1) 실행 중인 lease는 다른 실행이 최종 실패로 덮어쓰지 않는다.
      if ("PROCESSING".equals(state.getStatus()) && now.isBefore(state.getLeaseUntil()))
        throw new RetryDeferredException(state.getLeaseUntil());
      terminal(current, "RETRY_EXHAUSTED", "재시도 한도 또는 처리 기한을 초과했습니다.");
      return get(id).orElseThrow();
    }
    String token = UUID.randomUUID().toString();
    boolean expiredLease = "PROCESSING".equals(state.getStatus());
    try {
      Map<String, AttributeValue> values = new HashMap<>(Map.of(
          ":pending", s("PENDING"), ":retry", s("RETRY_WAIT"), ":processing", s("PROCESSING"),
          ":now", n(now), ":lease", n(now.plus(lease)), ":token", s(token), ":one", n(1)));
      values.put(":attempts", n(state.getAttemptCount()));
      values.put(":errorCode", s(expiredLease ? "LEASE_EXPIRED" : state.getLastErrorCode()));
      values.put(":errorMessage", s(expiredLease ? "이전 실행이 완료되지 않아 만료된 선점을 복구했습니다." : state.getLastErrorMessage()));
      ddb.updateItem(UpdateItemRequest.builder().tableName(table).key(key(id))
          .conditionExpression("attemptCount = :attempts AND nextRetryAt <= :now AND "
              + "(#st = :pending OR #st = :retry OR (#st = :processing AND leaseUntil <= :now))")
          .updateExpression("SET #st = :processing, leaseToken = :token, leaseUntil = :lease, "
              + "lastAttemptAt = :now, nextRetryAt = :lease, lastErrorCode = :errorCode, "
              + "lastErrorMessage = :errorMessage ADD attemptCount :one")
          .expressionAttributeNames(Map.of("#st", "status")).expressionAttributeValues(values).build());
    } catch (ConditionalCheckFailedException busy) {
      throw new RetryDeferredException(state.getNextRetryAt().isAfter(now) ? state.getNextRetryAt() : now.plusSeconds(5));
    }
    return RetryTask.of(current.getId(), current.getStage(), current.getPayload(),
        RetryState.of("PROCESSING", state.getAttemptCount() + 1, now, now.plus(lease),
            expiredLease ? "LEASE_EXPIRED" : state.getLastErrorCode(),
            expiredLease ? "이전 실행이 완료되지 않아 만료된 선점을 복구했습니다." : state.getLastErrorMessage(), now.plus(lease), token,
            state.getRetryDeadlineAt()));
  }

  public void done(RetryTask task) {
    finish(task, "DONE", Instant.EPOCH, task.getRetryState().getLastErrorCode(), task.getRetryState().getLastErrorMessage());
  }

  /** 업무의 원자적 완료를 확인한 호출자만 만료된 부가 기록을 정리한다. */
  public void completeCommitted(String id) {
    ddb.updateItem(UpdateItemRequest.builder().tableName(table).key(key(id))
        .conditionExpression("attribute_exists(id)")
        .updateExpression("SET #st = :done REMOVE retryPartition")
        .expressionAttributeNames(Map.of("#st", "status"))
        .expressionAttributeValues(Map.of(":done", s("DONE"))).build());
  }

  public Instant failed(RetryTask task, String code, String message, boolean retryable) {
    RetryState state = task.getRetryState();
    Instant now = clock.instant();
    boolean scheduled = task.getStage().endsWith("PUBLISH") || "PG_CONFIRM".equals(task.getStage());
    Instant next = now.plus(scheduled
        ? RetryBackoff.delay(Math.max(1, state.getAttemptCount()), Duration.ofMinutes(2), Duration.ofMinutes(15))
        : RetryBackoff.delay(Math.max(1, state.getAttemptCount())));
    boolean retry = retryable && state.getAttemptCount() < maxAttempts
        && next.isBefore(state.getRetryDeadlineAt());
    finish(task, retry ? "RETRY_WAIT" : "FAILED", next, code, message);
    return retry ? next : Instant.EPOCH;
  }

  private void finish(RetryTask task, String status, Instant next, String code, String message) {
    try (var cleanup = com.memecommerce.common.contract.retry.ExecutionBudget.cleanup()) {
    boolean retry = "RETRY_WAIT".equals(status);
    Map<String, AttributeValue> values = new HashMap<>(Map.of(":processing", s("PROCESSING"),
        ":token", s(task.getRetryState().getLeaseToken()), ":next", s(status), ":at", n(next),
        ":code", s(code), ":message", s(message.length() > 500 ? message.substring(0, 500) : message), ":zero", n(0)));
    if (retry) values.put(":partition", s(partition(task.getStage(), task.getId())));
    ddb.updateItem(UpdateItemRequest.builder().tableName(table).key(key(task.getId()))
        .conditionExpression("#st = :processing AND leaseToken = :token")
        .updateExpression("SET #st = :next, nextRetryAt = :at, lastErrorCode = :code, "
            + "lastErrorMessage = :message, leaseUntil = :zero"
            + (retry ? ", retryPartition = :partition" : " REMOVE retryPartition"))
        .expressionAttributeNames(Map.of("#st", "status"))
        .expressionAttributeValues(values).build());
    }
    if ("FAILED".equals(status)) emitTerminalFailure(task);
  }

  private void terminal(RetryTask task, String code, String message) {
    try (var cleanup = com.memecommerce.common.contract.retry.ExecutionBudget.cleanup()) {
    ddb.updateItem(UpdateItemRequest.builder().tableName(table).key(key(task.getId()))
        .conditionExpression("attemptCount = :attempts AND #st = :expected AND (#st <> :processing OR leaseUntil <= :now)")
        .updateExpression("SET #st = :failed, lastErrorCode = :code, lastErrorMessage = :message REMOVE retryPartition")
        .expressionAttributeNames(Map.of("#st", "status"))
        .expressionAttributeValues(Map.of(":attempts", n(task.getRetryState().getAttemptCount()),
            ":expected", s(task.getRetryState().getStatus()), ":processing", s("PROCESSING"), ":failed", s("FAILED"), ":now", n(clock.instant()),
            ":code", s(code), ":message", s(message))).build());
    }
    emitTerminalFailure(task);
  }

  private void emitTerminalFailure(RetryTask task) {
    // Payload와 PG 키는 로그에 노출하지 않는다.
    String stage = task.getStage().replaceAll("[^A-Z_]", "_");
    System.out.println("{\"_aws\":{\"Timestamp\":" + clock.millis()
        + ",\"CloudWatchMetrics\":[{\"Namespace\":\"MemeCommerce/Retry\",\"Dimensions\":[[\"stage\"]],"
        + "\"Metrics\":[{\"Name\":\"TerminalFailures\",\"Unit\":\"Count\"}]}]},\"stage\":\""
        + stage + "\",\"TerminalFailures\":1}");
  }

  public List<RetryTask> due(String stage, int limit) {
    List<RetryTask> tasks = new ArrayList<>();
    for (int shard = 0; shard < 8 && tasks.size() < limit; shard++) {
      ddb.query(QueryRequest.builder().tableName(table).indexName("RetryDueIndex")
          .keyConditionExpression("retryPartition = :partition AND nextRetryAt <= :now")
          .expressionAttributeValues(Map.of(":partition", s(stage + "#" + shard), ":now", n(clock.instant())))
          .limit(limit - tasks.size()).build()).items().forEach(item -> tasks.add(fromItem(item)));
    }
    return tasks;
  }

  private static Map<String, AttributeValue> item(RetryTask task) {
    RetryState state = task.getRetryState();
    Map<String, AttributeValue> item = new HashMap<>();
    item.put("id", s(task.getId())); item.put("stage", s(task.getStage())); item.put("payload", s(task.getPayload()));
    item.put("status", s(state.getStatus())); item.put("attemptCount", n(state.getAttemptCount()));
    item.put("lastAttemptAt", n(state.getLastAttemptAt())); item.put("nextRetryAt", n(state.getNextRetryAt()));
    item.put("lastErrorCode", s(state.getLastErrorCode())); item.put("lastErrorMessage", s(state.getLastErrorMessage()));
    item.put("leaseUntil", n(state.getLeaseUntil())); item.put("leaseToken", s(state.getLeaseToken()));
    item.put("retryDeadlineAt", n(state.getRetryDeadlineAt()));
    item.put("retryPartition", s(partition(task.getStage(), task.getId())));
    return item;
  }

  private static RetryTask fromItem(Map<String, AttributeValue> item) {
    return RetryTask.of(text(item, "id"), text(item, "stage"), text(item, "payload"),
        RetryState.of(text(item, "status"), (int) number(item, "attemptCount"), instant(item, "lastAttemptAt"),
            instant(item, "nextRetryAt"), text(item, "lastErrorCode"), text(item, "lastErrorMessage"),
            instant(item, "leaseUntil"), text(item, "leaseToken"), instant(item, "retryDeadlineAt")));
  }
  private static String partition(String stage, String id) { return stage + "#" + Math.floorMod(id.hashCode(), 8); }
  private static Map<String, AttributeValue> key(String id) { return Map.of("id", s(id)); }
  private static String text(Map<String, AttributeValue> item, String key) { return item.get(key).s(); }
  private static long number(Map<String, AttributeValue> item, String key) { return Long.parseLong(item.get(key).n()); }
  private static Instant instant(Map<String, AttributeValue> item, String key) { return Instant.ofEpochMilli(number(item, key)); }
  private static AttributeValue s(String value) { return AttributeValue.fromS(value); }
  private static AttributeValue n(long value) { return AttributeValue.fromN(Long.toString(value)); }
  private static AttributeValue n(Instant value) { return n(value.toEpochMilli()); }
}
