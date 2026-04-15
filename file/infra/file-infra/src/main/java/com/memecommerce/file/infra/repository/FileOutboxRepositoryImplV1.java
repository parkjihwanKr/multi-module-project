package com.memecommerce.file.infra.repository;

import com.memecommerce.file.infra.constants.FileOutboxConstants;
import com.memecommerce.file.infra.outbox.FileOutbox;
import com.memecommerce.file.infra.outbox.FileOutboxReason;
import com.memecommerce.file.infra.outbox.FileOutboxStatus;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import com.memecommerce.file.port.usecase.command.CreateFileCleanupOutboxCommand;
import com.memecommerce.file.port.usecase.result.GetFileOutboxResult;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ScanRequest;
import software.amazon.awssdk.services.dynamodb.model.ScanResponse;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class FileOutboxRepositoryImplV1 implements FileCleanupOutboxRepositoryV1 {

  private final DynamoDbClient dynamoDb;
  private final String tableName;

  public FileOutboxRepositoryImplV1(DynamoDbClient dynamoDb, String tableName) {
    this.dynamoDb = dynamoDb;
    this.tableName = tableName;
  }

  @Override
  public void put(CreateFileCleanupOutboxCommand command) {
    if (command == null) return;

    FileOutboxStatus status = safeStatus(command.getStatus());
    FileOutboxReason reason = safeReason(command.getReason());
    Instant createdAt = (command.getNow() == null ? Instant.now() : command.getNow());

    FileOutbox outbox = FileOutbox.builder()
        .id(command.getId())
        .status(status == null ? FileOutboxStatus.PENDING : status)
        .userSub(command.getUserSub())
        .pkList(command.getPkList())
        .skList(command.getSkList())
        .reason(reason == null ? FileOutboxReason.PRODUCT_CREATE_FAILED : reason)
        .createdAt(createdAt)
        .attempts(0L)
        .build();

    put(outbox);
  }

  public void put(FileOutbox outbox) {
    Map<String, AttributeValue> item = toItem(outbox);

    PutItemRequest req = PutItemRequest.builder()
        .tableName(tableName)
        .item(item)
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", FileOutboxConstants.ATTR_ID))
        .build();

    try {
      dynamoDb.putItem(req);
    } catch (ConditionalCheckFailedException ignore) {
      // Idempotent insert.
    }
  }

  @Override
  public Optional<GetFileOutboxResult> getOrEmpty(String id) {
    if (id == null || id.isBlank()) return Optional.empty();

    Map<String, AttributeValue> item = dynamoDb.getItem(
        GetItemRequest.builder()
            .tableName(tableName)
            .key(Map.of(FileOutboxConstants.ATTR_ID, AttributeValue.fromS(id)))
            .build()
    ).item();

    if (item == null || item.isEmpty()) return Optional.empty();

    FileOutbox outbox = toDomain(item);
    if (outbox == null) return Optional.empty();

    return Optional.of(
        GetFileOutboxResult.builder()
            .id(outbox.getId())
            .userSub(outbox.getUserSub())
            .pkList(outbox.getPkList())
            .skList(outbox.getSkList())
            .attempts(outbox.getAttempts())
            .build()
    );
  }

  @Override
  public List<GetFileOutboxResult> listPending(int limit, Instant now) {
    List<FileOutbox> outboxes = listPendingInternal(limit, now);

    List<GetFileOutboxResult> result = new ArrayList<>();
    for (FileOutbox outbox : outboxes) {
      if (outbox == null) continue;
      result.add(GetFileOutboxResult.builder()
          .id(outbox.getId())
          .userSub(outbox.getUserSub())
          .pkList(outbox.getPkList())
          .skList(outbox.getSkList())
          .attempts(outbox.getAttempts())
          .build());
    }
    return result;
  }

  @Override
  public boolean markProcessingIfClaimable(String id) {
    return updateStatusWithCondition(
        id,
        FileOutboxStatus.PROCESSING,
        "(#s = :pending OR #s = :failed)"
    );
  }

  @Override
  public boolean markDoneIfProcessing(String id) {
    return updateStatusWithCondition(
        id,
        FileOutboxStatus.DONE,
        "#s = :processing"
    );
  }

  @Override
  public boolean markFailedAndBackoffIfProcessing(
      String id, long attempts, Instant nextRetryAt, String message) {
    long nextRetryMs = (nextRetryAt == null ? Instant.now() : nextRetryAt).toEpochMilli();

    Map<String, String> names = new HashMap<>();
    names.put("#s", FileOutboxConstants.ATTR_STATUS);
    names.put("#a", FileOutboxConstants.ATTR_ATTEMPTS);
    names.put("#nr", FileOutboxConstants.ATTR_NEXT_RETRY_AT);
    names.put("#m", FileOutboxConstants.ATTR_LAST_ERROR_MESSAGE);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(":failed", AttributeValue.fromS(FileOutboxStatus.FAILED.name()));
    values.put(":a", AttributeValue.fromN(Long.toString(Math.max(0L, attempts))));
    values.put(":nr", AttributeValue.fromN(Long.toString(nextRetryMs)));
    values.put(":m", AttributeValue.fromS(message == null ? "" : message));
    values.put(":processing", AttributeValue.fromS(FileOutboxStatus.PROCESSING.name()));

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(tableName)
        .key(Map.of(FileOutboxConstants.ATTR_ID, AttributeValue.fromS(id)))
        .updateExpression("SET #s = :failed, #a = :a, #nr = :nr, #m = :m")
        .conditionExpression("#s = :processing")
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();

    try {
      dynamoDb.updateItem(req);
      return true;
    } catch (ConditionalCheckFailedException ignore) {
      return false;
    }
  }

  private boolean updateStatusWithCondition(
      String id,
      FileOutboxStatus newStatus,
      String conditionExpression
  ) {
    Map<String, String> names = new HashMap<>();
    names.put("#s", FileOutboxConstants.ATTR_STATUS);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(":new", AttributeValue.fromS(newStatus.name()));
    values.put(":pending", AttributeValue.fromS(FileOutboxStatus.PENDING.name()));
    values.put(":failed", AttributeValue.fromS(FileOutboxStatus.FAILED.name()));
    values.put(":processing", AttributeValue.fromS(FileOutboxStatus.PROCESSING.name()));

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(tableName)
        .key(Map.of(FileOutboxConstants.ATTR_ID, AttributeValue.fromS(id)))
        .updateExpression("SET #s = :new")
        .conditionExpression(conditionExpression)
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();

    try {
      dynamoDb.updateItem(req);
      return true;
    } catch (ConditionalCheckFailedException ignore) {
      return false;
    }
  }

  private Map<String, AttributeValue> toItem(FileOutbox outbox) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(FileOutboxConstants.ATTR_ID, AttributeValue.fromS(outbox.getId()));
    item.put(FileOutboxConstants.ATTR_STATUS, AttributeValue.fromS(outbox.getStatus().name()));
    item.put(FileOutboxConstants.ATTR_USER_SUB, AttributeValue.fromS(outbox.getUserSub()));
    item.put(FileOutboxConstants.ATTR_PK_LIST, toStringList(outbox.getPkList()));
    item.put(FileOutboxConstants.ATTR_SK_LIST, toStringList(outbox.getSkList()));
    item.put(FileOutboxConstants.ATTR_REASON, AttributeValue.fromS(outbox.getReason().name()));
    item.put(
        FileOutboxConstants.ATTR_CREATED_AT,
        AttributeValue.fromN(Long.toString(outbox.getCreatedAt().toEpochMilli()))
    );
    item.put(
        FileOutboxConstants.ATTR_ATTEMPTS,
        AttributeValue.fromN(Long.toString(outbox.getAttempts()))
    );
    return item;
  }

  private FileOutbox toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) return null;

    String id = getS(item, FileOutboxConstants.ATTR_ID);
    String status = getS(item, FileOutboxConstants.ATTR_STATUS);
    String userSub = getS(item, FileOutboxConstants.ATTR_USER_SUB);
    String reason = getS(item, FileOutboxConstants.ATTR_REASON);
    Long createdAtMs = getNLongObj(item, FileOutboxConstants.ATTR_CREATED_AT);
    Instant createdAt = (createdAtMs == null) ? Instant.EPOCH : Instant.ofEpochMilli(createdAtMs);
    long attempts = getNLong(item, FileOutboxConstants.ATTR_ATTEMPTS);

    return FileOutbox.builder()
        .id(id)
        .status(FileOutboxStatus.valueOf(status))
        .userSub(userSub)
        .pkList(getStringList(item, FileOutboxConstants.ATTR_PK_LIST))
        .skList(getStringList(item, FileOutboxConstants.ATTR_SK_LIST))
        .reason(FileOutboxReason.valueOf(reason))
        .createdAt(createdAt)
        .attempts(attempts)
        .build();
  }

  private static AttributeValue toStringList(List<String> values) {
    List<AttributeValue> out = new ArrayList<>();
    if (values != null) {
      for (String value : values) out.add(AttributeValue.fromS(value));
    }
    return AttributeValue.fromL(out);
  }

  private static List<String> getStringList(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.l() == null) return List.of();

    List<String> out = new ArrayList<>();
    for (AttributeValue attr : value.l()) {
      if (attr != null && attr.s() != null) out.add(attr.s());
    }
    return out;
  }

  private static String getS(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null ? null : value.s();
  }

  private static long getNLong(Map<String, AttributeValue> item, String key) {
    Long value = getNLongObj(item, key);
    return value == null ? 0L : value;
  }

  private static Long getNLongObj(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null || value.n().isBlank()) return null;
    return Long.parseLong(value.n());
  }

  private static FileOutboxStatus safeStatus(String value) {
    if (value == null || value.isBlank()) return null;
    try {
      return FileOutboxStatus.valueOf(value);
    } catch (Exception ignore) {
      return null;
    }
  }

  private static FileOutboxReason safeReason(String value) {
    if (value == null || value.isBlank()) return null;
    try {
      return FileOutboxReason.valueOf(value);
    } catch (Exception ignore) {
      return null;
    }
  }

  private List<FileOutbox> listPendingInternal(int limit, Instant now) {
    long nowMs = (now == null ? Instant.now() : now).toEpochMilli();
    int safeLimit = Math.max(1, limit);

    Map<String, String> names = new HashMap<>();
    names.put("#s", FileOutboxConstants.ATTR_STATUS);
    names.put("#nr", FileOutboxConstants.ATTR_NEXT_RETRY_AT);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(":pending", AttributeValue.fromS(FileOutboxStatus.PENDING.name()));
    values.put(":failed", AttributeValue.fromS(FileOutboxStatus.FAILED.name()));
    values.put(":now", AttributeValue.fromN(Long.toString(nowMs)));

    ScanRequest req = ScanRequest.builder()
        .tableName(tableName)
        .limit(safeLimit)
        .filterExpression(
            "(#s = :pending OR #s = :failed) AND (attribute_not_exists(#nr) OR #nr <= :now)"
        )
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();

    ScanResponse resp = dynamoDb.scan(req);

    List<FileOutbox> result = new ArrayList<>();
    for (Map<String, AttributeValue> item : resp.items()) {
      FileOutbox outbox = toDomain(item);
      if (outbox != null) result.add(outbox);
    }
    return result;
  }
}
