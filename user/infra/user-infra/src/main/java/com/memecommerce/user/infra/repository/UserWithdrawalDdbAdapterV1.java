package com.memecommerce.user.infra.repository;

import com.memecommerce.user.domain.entity.UserWithdrawalArchiveSnapshot;
import com.memecommerce.user.domain.policy.UserWithdrawalPolicy;
import com.memecommerce.user.infra.ddb.constants.UserDdbSchema;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionCheck;
import software.amazon.awssdk.services.dynamodb.model.Delete;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class UserWithdrawalDdbAdapterV1 {
  private static final int PAGE_SIZE = 25;
  private static final String READY = "READY";
  private static final String ARCHIVED = "ARCHIVED";
  private static final String ARCHIVED_AND_CLEANED = "ARCHIVED_AND_CLEANED";
  private static final Map<String, String> KEY_NAMES = Map.of(
      "#state", UserDdbSchema.FIELD_WITHDRAWAL_STATE, "#updated", UserDdbSchema.FIELD_UPDATED_AT);

  private final DynamoDbClient dynamoDb;
  private final String usersTable;
  private final String jobsTable;

  public UserWithdrawalDdbAdapterV1(DynamoDbClient dynamoDb, String usersTable, String jobsTable) {
    this.dynamoDb = Objects.requireNonNull(dynamoDb);
    this.usersTable = Objects.requireNonNull(usersTable);
    this.jobsTable = Objects.requireNonNull(jobsTable);
  }

  public QueryResponse queryDue(Instant now, Map<String, AttributeValue> cursor) {
    return dynamoDb.query(QueryRequest.builder()
        .tableName(usersTable)
        .indexName(UserDdbSchema.INDEX_WITHDRAWAL_STATE_UPDATED_AT)
        .keyConditionExpression("#state = :pending AND #updated <= :cutoff")
        .expressionAttributeNames(KEY_NAMES)
        .expressionAttributeValues(Map.of(
            ":pending", AttributeValue.fromS(UserWithdrawalPolicy.PENDING),
            ":cutoff", AttributeValue.fromN(Long.toString(UserWithdrawalPolicy.cutoff(now).toEpochMilli()))))
        .exclusiveStartKey(cursor)
        .limit(PAGE_SIZE)
        .build());
  }

  public void prepare(String sub, AttributeValue observedUpdatedAt, Instant now) {
    var userUpdate = Update.builder()
        .tableName(usersTable)
        .key(Map.of(UserDdbSchema.FIELD_SUB, AttributeValue.fromS(sub)))
        .conditionExpression("#state = :pending AND #deleted = :true AND #updated = :observed AND #updated <= :cutoff")
        .updateExpression("SET #state = :finalizing")
        .expressionAttributeNames(Map.of(
            "#state", UserDdbSchema.FIELD_WITHDRAWAL_STATE,
            "#deleted", UserDdbSchema.FIELD_DELETED,
            "#updated", UserDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            ":pending", AttributeValue.fromS(UserWithdrawalPolicy.PENDING),
            ":finalizing", AttributeValue.fromS(UserWithdrawalPolicy.FINALIZING),
            ":true", AttributeValue.fromBool(true),
            ":observed", observedUpdatedAt,
            ":cutoff", AttributeValue.fromN(Long.toString(UserWithdrawalPolicy.cutoff(now).toEpochMilli()))))
        .build();
    var job = Put.builder()
        .tableName(jobsTable)
        .conditionExpression("attribute_not_exists(#sub)")
        .expressionAttributeNames(Map.of("#sub", UserDdbSchema.FIELD_SUB))
        .item(Map.of(
            UserDdbSchema.FIELD_SUB, AttributeValue.fromS(sub),
            "status", AttributeValue.fromS(READY),
            "withdrawnAt", observedUpdatedAt,
            "preparedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli()))))
        .build();

    transact(
        TransactWriteItem.builder().update(userUpdate).build(),
        TransactWriteItem.builder().put(job).build());
  }

  public QueryResponse queryCompleted(Map<String, AttributeValue> cursor) {
    return queryJobs(ARCHIVED_AND_CLEANED, cursor);
  }

  public QueryResponse queryReady(Map<String, AttributeValue> cursor) {
    return queryJobs(READY, cursor);
  }

  private QueryResponse queryJobs(String status, Map<String, AttributeValue> cursor) {
    return dynamoDb.query(QueryRequest.builder()
        .tableName(jobsTable)
        .indexName("StatusPreparedAtIndex")
        .keyConditionExpression("#status = :status")
        .expressionAttributeNames(Map.of("#status", "status"))
        .expressionAttributeValues(Map.of(":status", AttributeValue.fromS(status)))
        .exclusiveStartKey(cursor)
        .limit(PAGE_SIZE)
        .build());
  }

  public Optional<UserWithdrawalArchiveSnapshot> getArchiveSnapshot(String sub, AttributeValue withdrawnAt, Instant now) {
    var profile = dynamoDb.getItem(GetItemRequest.builder()
        .tableName(usersTable)
        .key(Map.of(UserDdbSchema.FIELD_SUB, AttributeValue.fromS(sub)))
        .consistentRead(true)
        .projectionExpression("#id, pubId, providerName, #role, createdAt, deleted, withdrawalState, updatedAt")
        .expressionAttributeNames(Map.of("#id", UserDdbSchema.FIELD_ID, "#role", UserDdbSchema.FIELD_ROLE))
        .build()).item();
    long withdrawalMillis = Long.parseLong(withdrawnAt.n());
    if (!AttributeValue.fromBool(true).equals(profile.get(UserDdbSchema.FIELD_DELETED))
        || !AttributeValue.fromS(UserWithdrawalPolicy.FINALIZING).equals(profile.get(UserDdbSchema.FIELD_WITHDRAWAL_STATE))
        || !withdrawnAt.equals(profile.get(UserDdbSchema.FIELD_UPDATED_AT))
        || withdrawalMillis > UserWithdrawalPolicy.cutoff(now).toEpochMilli()) {
      return Optional.empty();
    }

    var createdAt = profile.get(UserDdbSchema.FIELD_CREATED_AT);
    return Optional.of(new UserWithdrawalArchiveSnapshot(1, sub,
        text(profile, UserDdbSchema.FIELD_ID), text(profile, UserDdbSchema.FIELD_PUB_ID),
        text(profile, UserDdbSchema.FIELD_PROVIDER_NAME), text(profile, UserDdbSchema.FIELD_ROLE),
        createdAt == null ? null : Long.valueOf(createdAt.n()), withdrawalMillis));
  }

  public boolean markArchived(String sub, AttributeValue withdrawnAt, String archiveKey, Instant now) {
    var key = Map.of(UserDdbSchema.FIELD_SUB, AttributeValue.fromS(sub));
    var userCheck = ConditionCheck.builder()
        .tableName(usersTable)
        .key(key)
        .conditionExpression("#deleted = :true AND #state = :finalizing AND #updated = :withdrawnAt")
        .expressionAttributeNames(Map.of(
            "#deleted", UserDdbSchema.FIELD_DELETED,
            "#state", UserDdbSchema.FIELD_WITHDRAWAL_STATE,
            "#updated", UserDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            ":true", AttributeValue.fromBool(true),
            ":finalizing", AttributeValue.fromS(UserWithdrawalPolicy.FINALIZING),
            ":withdrawnAt", withdrawnAt))
        .build();
    var jobUpdate = Update.builder()
        .tableName(jobsTable)
        .key(key)
        .conditionExpression("#status = :ready AND withdrawnAt = :withdrawnAt")
        .updateExpression("SET #status = :archived, archiveKey = :archiveKey, archivedAt = :archivedAt")
        .expressionAttributeNames(Map.of("#status", "status"))
        .expressionAttributeValues(Map.of(
            ":ready", AttributeValue.fromS(READY),
            ":archived", AttributeValue.fromS(ARCHIVED),
            ":withdrawnAt", withdrawnAt,
            ":archiveKey", AttributeValue.fromS(archiveKey),
            ":archivedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli()))))
        .build();
    return transact(TransactWriteItem.builder().conditionCheck(userCheck).build(),
        TransactWriteItem.builder().update(jobUpdate).build());
  }

  private static String text(Map<String, AttributeValue> profile, String key) {
    var attribute = profile.get(key);
    return attribute == null ? null : attribute.s();
  }

  public void hardDelete(String sub, AttributeValue withdrawnAt, Instant now) {
    var key = Map.of(UserDdbSchema.FIELD_SUB, AttributeValue.fromS(sub));
    var userDelete = Delete.builder()
        .tableName(usersTable)
        .key(key)
        .conditionExpression(
            "#deleted = :true AND #state = :finalizing AND #updated = :withdrawnAt AND #updated <= :cutoff")
        .expressionAttributeNames(Map.of(
            "#deleted", UserDdbSchema.FIELD_DELETED,
            "#state", UserDdbSchema.FIELD_WITHDRAWAL_STATE,
            "#updated", UserDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            ":true", AttributeValue.fromBool(true),
            ":finalizing", AttributeValue.fromS(UserWithdrawalPolicy.FINALIZING),
            ":withdrawnAt", withdrawnAt,
            ":cutoff", AttributeValue.fromN(Long.toString(UserWithdrawalPolicy.cutoff(now).toEpochMilli()))))
        .build();
    var jobDelete = Delete.builder()
        .tableName(jobsTable)
        .key(key)
        .conditionExpression("#status = :complete AND #withdrawnAt = :withdrawnAt")
        .expressionAttributeNames(Map.of("#status", "status", "#withdrawnAt", "withdrawnAt"))
        .expressionAttributeValues(Map.of(
            ":complete", AttributeValue.fromS(ARCHIVED_AND_CLEANED),
            ":withdrawnAt", withdrawnAt))
        .build();
    transact(
        TransactWriteItem.builder().delete(userDelete).build(),
        TransactWriteItem.builder().delete(jobDelete).build());
  }

  private boolean transact(TransactWriteItem userChange, TransactWriteItem jobChange) {
    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(userChange, jobChange)
          .build());
      return true;
    } catch (TransactionCanceledException e) {
      List<String> causes = e.cancellationReasons().stream().map(reason -> reason.code()).toList();
      if (!causes.contains("ConditionalCheckFailed")
          || causes.stream().anyMatch(code -> !"ConditionalCheckFailed".equals(code) && !"None".equals(code))) {
        throw e;
      }
      // 이전 조회 뒤 다른 요청이 사용자의 상태나 최종 탈퇴 작업을 변경했다.
      return false;
    }
  }
}
