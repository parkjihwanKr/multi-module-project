package com.memecommerce.file.infra.outbox.repository;

import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.conditionAttributeNotExistsId;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.conditionProcessing;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.filterClaimableByNow;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.namesForClaimableScan;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.namesForFailed;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.namesForFailedAndBackoff;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.namesForId;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.namesForStatus;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.updateFailed;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.updateFailedAndBackoff;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.updateStatus;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.valueAttempts;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.valueFailed;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.valueLastErrorMessage;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.valueNew;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.valueNextRetryAt;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.valueNow;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.valuePending;
import static com.memecommerce.file.infra.outbox.constants.FileOutboxDdbExpressions.valueProcessing;

import com.memecommerce.file.infra.ddb.schema.FileOutboxDdbSchema;
import com.memecommerce.file.infra.outbox.command.CreateFileCleanupOutboxCommand;
import com.memecommerce.file.infra.outbox.entity.FileOutbox;
import com.memecommerce.file.infra.outbox.entity.FileOutboxEventType;
import com.memecommerce.file.infra.outbox.entity.FileOutboxReason;
import com.memecommerce.file.infra.outbox.entity.FileOutboxStatus;
import com.memecommerce.file.infra.outbox.entity.FileOutboxTarget;
import com.memecommerce.file.port.service.FileUploadWorkflowPortV1;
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

public class FileOutboxRepositoryImplV1 implements FileUploadWorkflowPortV1 {

  private final DynamoDbClient dynamoDb;
  private final String tableName;

  public FileOutboxRepositoryImplV1(DynamoDbClient dynamoDb, String tableName) {
    this.dynamoDb = dynamoDb;
    this.tableName = tableName;
  }

  public void put(CreateFileCleanupOutboxCommand command) {
    if (command == null) return;

    FileOutboxStatus status = safeStatus(command.getStatus());
    FileOutboxReason reason = safeReason(command.getReason());
    Instant createdAt = command.getNow() == null ? Instant.now() : command.getNow();

    FileOutbox outbox =
        FileOutbox.builder()
            .id(command.getId())
            .status(status == null ? FileOutboxStatus.PENDING : status)
            .userSub(command.getUserSub())
            .targets(command.getTargets())
            .reason(reason == null ? FileOutboxReason.PRODUCT_CREATE_FAILED : reason)
            .createdAt(createdAt)
            .attempts(0L)
            .build();

    put(outbox);
  }

  @Override
  public void createWaitingForUpload(
      String uploadIntentId,
      String userSub,
      String eventType,
      String workflowPayload,
      List<String> expectedObjectKeys) {
    put(
        FileOutbox.builder()
            .id(uploadIntentId)
            .eventType(FileOutboxEventType.from(eventType))
            .workflowPayload(workflowPayload)
            .expectedObjectKeys(
                expectedObjectKeys == null ? List.of() : List.copyOf(expectedObjectKeys))
            .status(FileOutboxStatus.PENDING)
            .userSub(userSub)
            .targets(List.of())
            .reason(FileOutboxReason.UNKNOWN)
            .createdAt(Instant.now())
            .attempts(0L)
            .build());
  }

  public void put(FileOutbox outbox) {
    if (outbox == null) return;

    Map<String, AttributeValue> item = toItem(outbox);

    PutItemRequest request =
        PutItemRequest.builder()
            .tableName(tableName)
            .item(item)
            .conditionExpression(conditionAttributeNotExistsId())
            .expressionAttributeNames(namesForId())
            .build();

    try {
      dynamoDb.putItem(request);
    } catch (ConditionalCheckFailedException ignore) {
      // 동일한 파일 생성 요청은 멱등 처리한다.
    }
  }

  public Optional<GetFileOutboxResult> getOrEmpty(String id) {
    if (id == null || id.isBlank()) return Optional.empty();

    Map<String, AttributeValue> item =
        dynamoDb.getItem(GetItemRequest.builder().tableName(tableName).key(key(id)).build()).item();

    if (item == null || item.isEmpty()) return Optional.empty();

    FileOutbox outbox = toDomain(item);
    if (outbox == null) return Optional.empty();

    return Optional.of(toResult(outbox));
  }

  public List<GetFileOutboxResult> listPending(int limit, Instant now) {
    List<FileOutbox> outboxes = listPendingInternal(limit, now);
    List<GetFileOutboxResult> result = new ArrayList<>();

    for (FileOutbox outbox : outboxes) {
      if (outbox == null) continue;
      result.add(toResult(outbox));
    }

    return result;
  }

  public boolean markProcessingIfClaimable(String id) {
    if (id == null || id.isBlank()) return false;
    long now = Instant.now().toEpochMilli();
    try {
      dynamoDb.updateItem(
          UpdateItemRequest.builder()
              .tableName(tableName)
              .key(key(id))
              .updateExpression("SET #status = :processing, processingAt = :now")
              .conditionExpression(
                  "#status IN (:pending, :failed) OR (#status = :processing AND"
                      + " (attribute_not_exists(processingAt) OR processingAt < :expired))")
              .expressionAttributeNames(Map.of("#status", "status"))
              .expressionAttributeValues(
                  Map.of(
                      ":processing",
                      AttributeValue.fromS("PROCESSING"),
                      ":pending",
                      AttributeValue.fromS("PENDING"),
                      ":failed",
                      AttributeValue.fromS("FAILED"),
                      ":now",
                      AttributeValue.fromN(Long.toString(now)),
                      ":expired",
                      AttributeValue.fromN(Long.toString(now - 2 * 60 * 1000L))))
              .build());
      return true;
    } catch (ConditionalCheckFailedException exception) {
      return false;
    }
  }

  public void markTerminalAndCreateCleanup(String sourceId, FileOutbox cleanup) {
    // 최종 실패와 정리 요청을 함께 저장해 정리 이벤트 유실을 방지한다.
    try {
      dynamoDb.transactWriteItems(
          software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest.builder()
              .transactItems(
                  software.amazon.awssdk.services.dynamodb.model.TransactWriteItem.builder()
                      .update(
                          software.amazon.awssdk.services.dynamodb.model.Update.builder()
                              .tableName(tableName)
                              .key(key(sourceId))
                              .updateExpression("SET #status = :terminal")
                              .conditionExpression("#status = :processing")
                              .expressionAttributeNames(Map.of("#status", "status"))
                              .expressionAttributeValues(
                                  Map.of(
                                      ":terminal",
                                      AttributeValue.fromS("TERMINAL_FAILED"),
                                      ":processing",
                                      AttributeValue.fromS("PROCESSING")))
                              .build())
                      .build(),
                  software.amazon.awssdk.services.dynamodb.model.TransactWriteItem.builder()
                      .put(
                          software.amazon.awssdk.services.dynamodb.model.Put.builder()
                              .tableName(tableName)
                              .item(toItem(cleanup))
                              .conditionExpression("attribute_not_exists(id)")
                              .build())
                      .build())
              .build());
    } catch (
        software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException exception) {
      if (exception.cancellationReasons().stream()
              .allMatch(
                  reason ->
                      "None".equals(reason.code())
                          || "ConditionalCheckFailed".equals(reason.code()))
          && exception.cancellationReasons().stream()
              .anyMatch(reason -> "ConditionalCheckFailed".equals(reason.code()))) return;
      throw exception;
    }
  }

  public boolean markDoneIfProcessing(String id) {
    return updateStatusWithCondition(id, FileOutboxStatus.DONE, conditionProcessing());
  }

  public boolean markTerminalFailedIfProcessing(String id) {
    return updateStatusWithCondition(id, FileOutboxStatus.TERMINAL_FAILED, conditionProcessing());
  }

  public boolean markFailedAndBackoffIfProcessing(
      String id, long attempts, Instant nextRetryAt, String message) {
    if (id == null || id.isBlank()) return false;

    long nextRetryMs = (nextRetryAt == null ? Instant.now() : nextRetryAt).toEpochMilli();

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(valueFailed(), AttributeValue.fromS(FileOutboxStatus.FAILED.name()));
    values.put(valueAttempts(), AttributeValue.fromN(Long.toString(Math.max(0L, attempts))));
    values.put(valueNextRetryAt(), AttributeValue.fromN(Long.toString(nextRetryMs)));
    values.put(valueLastErrorMessage(), AttributeValue.fromS(message == null ? "" : message));
    values.put(valueProcessing(), AttributeValue.fromS(FileOutboxStatus.PROCESSING.name()));

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(tableName)
            .key(key(id))
            .updateExpression(updateFailedAndBackoff())
            .conditionExpression(conditionProcessing())
            .expressionAttributeNames(namesForFailedAndBackoff())
            .expressionAttributeValues(values)
            .build();

    try {
      dynamoDb.updateItem(request);
      return true;
    } catch (ConditionalCheckFailedException ignore) {
      return false;
    }
  }

  private boolean updateStatusWithCondition(
      String id, FileOutboxStatus newStatus, String conditionExpression) {
    if (id == null || id.isBlank()) return false;
    if (newStatus == null) return false;

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(valueNew(), AttributeValue.fromS(newStatus.name()));
    if (newStatus == FileOutboxStatus.PROCESSING) {
      values.put(valuePending(), AttributeValue.fromS(FileOutboxStatus.PENDING.name()));
      values.put(valueFailed(), AttributeValue.fromS(FileOutboxStatus.FAILED.name()));
    } else {
      values.put(valueProcessing(), AttributeValue.fromS(FileOutboxStatus.PROCESSING.name()));
    }

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(tableName)
            .key(key(id))
            .updateExpression(updateStatus())
            .conditionExpression(conditionExpression)
            .expressionAttributeNames(namesForStatus())
            .expressionAttributeValues(values)
            .build();

    try {
      dynamoDb.updateItem(request);
      return true;
    } catch (ConditionalCheckFailedException ignore) {
      return false;
    }
  }

  private List<FileOutbox> listPendingInternal(int limit, Instant now) {
    long nowMs = (now == null ? Instant.now() : now).toEpochMilli();
    int safeLimit = Math.max(1, limit);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(valuePending(), AttributeValue.fromS(FileOutboxStatus.PENDING.name()));
    values.put(valueFailed(), AttributeValue.fromS(FileOutboxStatus.FAILED.name()));
    values.put(valueNow(), AttributeValue.fromN(Long.toString(nowMs)));

    ScanRequest request =
        ScanRequest.builder()
            .tableName(tableName)
            .limit(safeLimit)
            .filterExpression(filterClaimableByNow())
            .expressionAttributeNames(namesForClaimableScan())
            .expressionAttributeValues(values)
            .build();

    ScanResponse response = dynamoDb.scan(request);

    List<FileOutbox> result = new ArrayList<>();
    for (Map<String, AttributeValue> item : response.items()) {
      FileOutbox outbox = toDomain(item);
      if (outbox != null) result.add(outbox);
    }

    return result;
  }

  private Map<String, AttributeValue> toItem(FileOutbox outbox) {
    Map<String, AttributeValue> item = new HashMap<>();

    putS(item, FileOutboxDdbSchema.FIELD_ID, outbox.getId());
    putS(
        item,
        FileOutboxDdbSchema.FIELD_EVENT_TYPE,
        (outbox.getEventType() == null
                ? FileOutboxEventType.FILE_CLEANUP_REQUESTED
                : outbox.getEventType())
            .name());
    putS(item, FileOutboxDdbSchema.FIELD_WORKFLOW_PAYLOAD, outbox.getWorkflowPayload());
    item.put(
        FileOutboxDdbSchema.FIELD_EXPECTED_OBJECT_KEYS,
        toStringList(outbox.getExpectedObjectKeys()));
    putS(item, FileOutboxDdbSchema.FIELD_STATUS, outbox.getStatus().name());
    putS(item, FileOutboxDdbSchema.FIELD_USER_SUB, outbox.getUserSub());
    item.put(FileOutboxDdbSchema.FIELD_TARGETS, toTargetList(outbox.getTargets()));
    putS(item, FileOutboxDdbSchema.FIELD_REASON, outbox.getReason().name());
    putN(item, FileOutboxDdbSchema.FIELD_CREATED_AT, outbox.getCreatedAt().toEpochMilli());
    putN(item, FileOutboxDdbSchema.FIELD_ATTEMPTS, outbox.getAttempts());

    return item;
  }

  private FileOutbox toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) return null;

    String id = getS(item, FileOutboxDdbSchema.FIELD_ID);
    String eventType = getS(item, FileOutboxDdbSchema.FIELD_EVENT_TYPE);
    String workflowPayload = getS(item, FileOutboxDdbSchema.FIELD_WORKFLOW_PAYLOAD);
    String status = getS(item, FileOutboxDdbSchema.FIELD_STATUS);
    String userSub = getS(item, FileOutboxDdbSchema.FIELD_USER_SUB);
    String reason = getS(item, FileOutboxDdbSchema.FIELD_REASON);

    Long createdAtMs = getNLongObj(item, FileOutboxDdbSchema.FIELD_CREATED_AT);
    Instant createdAt = createdAtMs == null ? Instant.EPOCH : Instant.ofEpochMilli(createdAtMs);

    return FileOutbox.builder()
        .id(id)
        .eventType(FileOutboxEventType.from(eventType))
        .workflowPayload(workflowPayload)
        .expectedObjectKeys(getStringList(item, FileOutboxDdbSchema.FIELD_EXPECTED_OBJECT_KEYS))
        .status(FileOutboxStatus.from(status))
        .userSub(userSub)
        .targets(getTargetList(item))
        .reason(FileOutboxReason.from(reason))
        .createdAt(createdAt)
        .attempts(getNLong(item, FileOutboxDdbSchema.FIELD_ATTEMPTS))
        .build();
  }

  private static GetFileOutboxResult toResult(FileOutbox outbox) {
    return GetFileOutboxResult.builder()
        .id(outbox.getId())
        .eventType(outbox.getEventType() == null ? null : outbox.getEventType().name())
        .userSub(outbox.getUserSub())
        .workflowPayload(outbox.getWorkflowPayload())
        .expectedObjectKeys(
            outbox.getExpectedObjectKeys() == null
                ? List.of()
                : List.copyOf(outbox.getExpectedObjectKeys()))
        .targets(toResultTargets(outbox.getTargets()))
        .reason(outbox.getReason() == null ? null : outbox.getReason().name())
        .attempts(outbox.getAttempts())
        .build();
  }

  private static List<GetFileOutboxResult.Target> toResultTargets(List<FileOutboxTarget> targets) {
    if (targets == null || targets.isEmpty()) return List.of();

    List<GetFileOutboxResult.Target> result = new ArrayList<>();
    for (FileOutboxTarget target : targets) {
      if (target == null) continue;
      result.add(GetFileOutboxResult.Target.of(target.getPk(), target.getSk()));
    }

    return List.copyOf(result);
  }

  private static Map<String, AttributeValue> key(String id) {
    return Map.of(FileOutboxDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }

  private static void putS(Map<String, AttributeValue> item, String key, String value) {
    if (value == null) return;
    item.put(key, AttributeValue.fromS(value));
  }

  private static void putN(Map<String, AttributeValue> item, String key, long value) {
    item.put(key, AttributeValue.fromN(Long.toString(value)));
  }

  private static AttributeValue toTargetList(List<FileOutboxTarget> targets) {
    List<AttributeValue> out = new ArrayList<>();

    if (targets != null) {
      for (FileOutboxTarget target : targets) {
        if (target == null) continue;
        if (target.getPk() == null || target.getPk().isBlank()) continue;
        if (target.getSk() == null || target.getSk().isBlank()) continue;

        Map<String, AttributeValue> map = new HashMap<>();
        map.put(FileOutboxDdbSchema.FIELD_TARGET_PK, AttributeValue.fromS(target.getPk()));
        map.put(FileOutboxDdbSchema.FIELD_TARGET_SK, AttributeValue.fromS(target.getSk()));

        out.add(AttributeValue.fromM(map));
      }
    }

    return AttributeValue.fromL(out);
  }

  public boolean markFailedIfProcessing(String id, long attempts, String message) {
    if (id == null || id.isBlank()) return false;

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(valueFailed(), AttributeValue.fromS(FileOutboxStatus.FAILED.name()));
    values.put(valueAttempts(), AttributeValue.fromN(Long.toString(Math.max(0L, attempts))));
    values.put(valueLastErrorMessage(), AttributeValue.fromS(message == null ? "" : message));
    values.put(valueProcessing(), AttributeValue.fromS(FileOutboxStatus.PROCESSING.name()));

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(tableName)
            .key(key(id))
            .updateExpression(updateFailed())
            .conditionExpression(conditionProcessing())
            .expressionAttributeNames(namesForFailed())
            .expressionAttributeValues(values)
            .build();

    try {
      dynamoDb.updateItem(request);
      return true;
    } catch (ConditionalCheckFailedException ignore) {
      return false;
    }
  }

  private static AttributeValue toStringList(List<String> values) {
    List<AttributeValue> result = new ArrayList<>();
    if (values != null) {
      for (String value : values) {
        if (value != null && !value.isBlank()) result.add(AttributeValue.fromS(value));
      }
    }
    return AttributeValue.fromL(result);
  }

  private static List<String> getStringList(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.l() == null || value.l().isEmpty()) return List.of();
    List<String> result = new ArrayList<>();
    for (AttributeValue attribute : value.l()) {
      if (attribute != null && attribute.s() != null && !attribute.s().isBlank()) {
        result.add(attribute.s());
      }
    }
    return List.copyOf(result);
  }

  private static List<FileOutboxTarget> getTargetList(Map<String, AttributeValue> item) {
    AttributeValue value = item.get(FileOutboxDdbSchema.FIELD_TARGETS);
    if (value == null || value.l() == null || value.l().isEmpty()) {
      return List.of();
    }

    List<FileOutboxTarget> targets = new ArrayList<>();

    for (AttributeValue attr : value.l()) {
      if (attr == null || attr.m() == null || attr.m().isEmpty()) continue;

      Map<String, AttributeValue> targetMap = attr.m();
      String pk = getS(targetMap, FileOutboxDdbSchema.FIELD_TARGET_PK);
      String sk = getS(targetMap, FileOutboxDdbSchema.FIELD_TARGET_SK);

      if (pk == null || pk.isBlank()) continue;
      if (sk == null || sk.isBlank()) continue;

      targets.add(FileOutboxTarget.of(pk, sk));
    }

    return List.copyOf(targets);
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
}
