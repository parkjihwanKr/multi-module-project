package com.memecommerce.file.infra.repository;

import com.memecommerce.file.domain.outbox.FileCleanupOutbox;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ScanRequest;
import software.amazon.awssdk.services.dynamodb.model.ScanResponse;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class FileCleanupOutboxRepositoryImplV1 implements FileCleanupOutboxRepositoryV1 {

  // ===== domain fields (FileCleanupOutbox) =====
  private static final String ATTR_ID = "id";                // PK
  private static final String ATTR_STATUS = "status";        // PENDING/PROCESSING/DONE/FAILED
  private static final String ATTR_USER_SUB = "userSub";
  private static final String ATTR_PK_LIST = "pkList";       // List<String>
  private static final String ATTR_SK_LIST = "skList";       // List<String>
  private static final String ATTR_REASON = "reason";        // PRODUCT_CREATE_FAILED
  private static final String ATTR_CREATED_AT = "createdAt"; // epoch milli (Number)
  private static final String ATTR_ATTEMPTS = "attempts";    // Number

  // ===== extended fields (ddb only) =====
  private static final String ATTR_NEXT_RETRY_AT = "nextRetryAt";           // epoch milli (Number)
  private static final String ATTR_LAST_ERROR_MESSAGE = "lastErrorMessage"; // String

  private final DynamoDbClient dynamoDb;
  private final String tableName;

  public FileCleanupOutboxRepositoryImplV1(DynamoDbClient dynamoDb, String tableName) {
    this.dynamoDb = dynamoDb;
    this.tableName = tableName;
  }

  @Override
  public void put(FileCleanupOutbox outbox) {
    Map<String, AttributeValue> item = toItem(outbox);

    PutItemRequest req = PutItemRequest.builder()
        .tableName(tableName)
        .item(item)
        // outbox overwrite 방지(멱등). 이미 있으면 무시.
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", ATTR_ID))
        .build();

    try {
      dynamoDb.putItem(req);
    } catch (ConditionalCheckFailedException ignore) {
      // 이미 존재하면 멱등 처리
    }
  }

  @Override
  public List<FileCleanupOutbox> listPending(int limit, Instant now) {
    long nowMs = (now == null ? Instant.now() : now).toEpochMilli();
    int safeLimit = Math.max(1, limit);

    Map<String, String> names = new HashMap<>();
    names.put("#s", ATTR_STATUS);
    names.put("#nr", ATTR_NEXT_RETRY_AT);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(":pending", AttributeValue.fromS(FileCleanupOutbox.Status.PENDING.name()));
    values.put(":failed", AttributeValue.fromS(FileCleanupOutbox.Status.FAILED.name()));
    values.put(":now", AttributeValue.fromN(Long.toString(nowMs)));

    // (PENDING or FAILED) AND (nextRetryAt missing OR nextRetryAt <= now)
    String filterExpr =
        "(#s = :pending OR #s = :failed) AND (attribute_not_exists(#nr) OR #nr <= :now)";

    ScanRequest req = ScanRequest.builder()
        .tableName(tableName)
        .limit(safeLimit)
        .filterExpression(filterExpr)
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();

    ScanResponse resp = dynamoDb.scan(req);

    List<FileCleanupOutbox> result = new ArrayList<>();
    for (Map<String, AttributeValue> item : resp.items()) {
      // DONE/PROCESSING 같은게 섞여 들어올 여지는 filter로 거의 없지만, 안전하게 한번 더 방어
      FileCleanupOutbox o = toDomain(item);
      if (o != null) result.add(o);
    }
    return result;
  }

  @Override
  public void markProcessing(String id) {
    // (PENDING or FAILED) -> PROCESSING
    updateStatusWithCondition(
        id,
        FileCleanupOutbox.Status.PROCESSING,
        "(#s = :pending OR #s = :failed)"
    );
  }

  @Override
  public void markDone(String id) {
    // PROCESSING -> DONE
    updateStatusWithCondition(
        id,
        FileCleanupOutbox.Status.DONE,
        "#s = :processing"
    );
  }

  @Override
  public void markFailedAndBackoff(String id, long attempts, Instant nextRetryAt, String message) {
    long nextRetryMs = (nextRetryAt == null ? Instant.now() : nextRetryAt).toEpochMilli();

    Map<String, String> names = new HashMap<>();
    names.put("#s", ATTR_STATUS);
    names.put("#a", ATTR_ATTEMPTS);
    names.put("#nr", ATTR_NEXT_RETRY_AT);
    names.put("#m", ATTR_LAST_ERROR_MESSAGE);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(":failed", AttributeValue.fromS(FileCleanupOutbox.Status.FAILED.name()));
    values.put(":a", AttributeValue.fromN(Long.toString(Math.max(0L, attempts))));
    values.put(":nr", AttributeValue.fromN(Long.toString(nextRetryMs)));
    values.put(":m", AttributeValue.fromS(message == null ? "" : message));
    values.put(":processing", AttributeValue.fromS(FileCleanupOutbox.Status.PROCESSING.name()));

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(tableName)
        .key(Map.of(ATTR_ID, AttributeValue.fromS(id)))
        .updateExpression("SET #s = :failed, #a = :a, #nr = :nr, #m = :m")
        // 중복 워커 경쟁에서 DONE 이후 FAILED로 덮어쓰는 것 방지
        .conditionExpression("#s = :processing")
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();

    try {
      dynamoDb.updateItem(req);
    } catch (ConditionalCheckFailedException ignore) {
      // 이미 DONE이거나 상태가 달라졌으면 멱등 처리
    }
  }

  private void updateStatusWithCondition(
      String id,
      FileCleanupOutbox.Status newStatus,
      String conditionExpression
  ) {
    Map<String, String> names = new HashMap<>();
    names.put("#s", ATTR_STATUS);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(":new", AttributeValue.fromS(newStatus.name()));
    values.put(":pending", AttributeValue.fromS(FileCleanupOutbox.Status.PENDING.name()));
    values.put(":failed", AttributeValue.fromS(FileCleanupOutbox.Status.FAILED.name()));
    values.put(":processing", AttributeValue.fromS(FileCleanupOutbox.Status.PROCESSING.name()));

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(tableName)
        .key(Map.of(ATTR_ID, AttributeValue.fromS(id)))
        .updateExpression("SET #s = :new")
        .conditionExpression(conditionExpression)
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();

    try {
      dynamoDb.updateItem(req);
    } catch (ConditionalCheckFailedException ignore) {
      // 멱등 처리:
      // - 이미 다른 워커가 가져갔거나
      // - 이미 DONE이거나
      // - 이미 PROCESSING인데 또 처리하려는 경우
    }
  }

  private Map<String, AttributeValue> toItem(FileCleanupOutbox o) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(ATTR_ID, AttributeValue.fromS(o.getId()));
    item.put(ATTR_STATUS, AttributeValue.fromS(o.getStatus().name()));
    item.put(ATTR_USER_SUB, AttributeValue.fromS(o.getUserSub()));
    item.put(ATTR_PK_LIST, toStringList(o.getPkList()));
    item.put(ATTR_SK_LIST, toStringList(o.getSkList()));
    item.put(ATTR_REASON, AttributeValue.fromS(o.getReason().name()));
    item.put(ATTR_CREATED_AT, AttributeValue.fromN(Long.toString(o.getCreatedAt().toEpochMilli())));
    item.put(ATTR_ATTEMPTS, AttributeValue.fromN(Long.toString(o.getAttempts())));
    return item;
  }

  private FileCleanupOutbox toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) return null;

    String id = getS(item, ATTR_ID);
    String statusS = getS(item, ATTR_STATUS);
    String userSub = getS(item, ATTR_USER_SUB);
    String reasonS = getS(item, ATTR_REASON);

    Long createdAtMs = getNLongObj(item, ATTR_CREATED_AT);
    Instant createdAt = (createdAtMs == null) ? Instant.EPOCH : Instant.ofEpochMilli(createdAtMs);

    long attempts = getNLong(item, ATTR_ATTEMPTS);

    List<String> pkList = getStringList(item, ATTR_PK_LIST);
    List<String> skList = getStringList(item, ATTR_SK_LIST);

    // 도메인 생성 규칙은 pendingProductCreateFailed 같은 팩토리를 쓰지만,
    // Repository는 "재구성"이 목적이라 builder를 사용(불변 유지).
    return FileCleanupOutbox.builder()
        .id(id)
        .status(FileCleanupOutbox.Status.valueOf(statusS))
        .userSub(userSub)
        .pkList(pkList)
        .skList(skList)
        .reason(FileCleanupOutbox.Reason.valueOf(reasonS))
        .createdAt(createdAt)
        .attempts(attempts)
        .build();
  }

  private static AttributeValue toStringList(List<String> xs) {
    List<AttributeValue> list = new ArrayList<>();
    if (xs != null) {
      for (String s : xs) list.add(AttributeValue.fromS(s));
    }
    return AttributeValue.fromL(list);
  }

  private static List<String> getStringList(Map<String, AttributeValue> item, String k) {
    AttributeValue v = item.get(k);
    if (v == null || v.l() == null) return List.of();
    List<String> out = new ArrayList<>();
    for (AttributeValue av : v.l()) {
      if (av != null && av.s() != null) out.add(av.s());
    }
    return out;
  }

  private static String getS(Map<String, AttributeValue> item, String k) {
    AttributeValue v = item.get(k);
    return (v == null) ? null : v.s();
  }

  private static long getNLong(Map<String, AttributeValue> item, String k) {
    Long x = getNLongObj(item, k);
    return x == null ? 0L : x;
  }

  private static Long getNLongObj(Map<String, AttributeValue> item, String k) {
    AttributeValue v = item.get(k);
    if (v == null || v.n() == null || v.n().isBlank()) return null;
    return Long.parseLong(v.n());
  }
}
