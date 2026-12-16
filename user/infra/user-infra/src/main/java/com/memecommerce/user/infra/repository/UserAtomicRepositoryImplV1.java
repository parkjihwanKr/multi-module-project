package com.memecommerce.user.infra.repository;

import static com.memecommerce.user.infra.ddb.mapper.UserDdbAttributeValues.bool;
import static com.memecommerce.user.infra.ddb.mapper.UserDdbAttributeValues.n;
import static com.memecommerce.user.infra.ddb.mapper.UserDdbAttributeValues.s;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.entity.UserOutbox;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.domain.policy.UserWithdrawalPolicy;
import com.memecommerce.user.infra.constants.UserDdbExpressions;
import com.memecommerce.user.infra.constants.UserDdbTokens;
import com.memecommerce.user.infra.ddb.constants.UserDdbSchema;
import com.memecommerce.user.infra.ddb.mapper.UserRecordMapper;
import com.memecommerce.user.infra.ddb.support.UserRepositorySupport;
import com.memecommerce.user.infra.validator.UserValidator;
import com.memecommerce.user.port.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.port.usecase.command.PatchUserCommand;
import com.memecommerce.user.port.usecase.command.PatchUserRoleCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class UserAtomicRepositoryImplV1 implements UserAtomicRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final String outboxTable;
  private final UserValidator validator;

  public UserAtomicRepositoryImplV1(
      DynamoDbClient dynamoDbClient,
      String table,
      String outboxTable,
      UserValidator validator
  ) {
    this.dynamoDbClient = UserRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = UserRepositorySupport.requireTable(table);
    this.outboxTable = UserRepositorySupport.requireTable(outboxTable);
    this.validator = validator;
  }

  @Override
  public void create(User user) {
    final Instant now = user.getCreatedAt();
    validator.validateUser(user);

    PutItemRequest request =
        PutItemRequest.builder()
            .tableName(table)
            .item(UserRecordMapper.toCreateItem(user, now))
            .conditionExpression(UserDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_SUB)
            .expressionAttributeNames(UserDdbExpressions.existsSubExpressionAttributeNames())
            .build();

    try {
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new UserCustomException(UserExceptionCode.CONFLICT);
    }
  }

  @Override
  public User updateLastLoginAt(String sub, Instant now) {
    validator.validateSub(sub);

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(pk(sub))
            .updateExpression(UserDdbExpressions.UPDATE_LAST_LOGIN_AT)
            .conditionExpression(UserDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_SUB)
            .expressionAttributeNames(UserDdbExpressions.updateLastLoginAtExpressionAttributeNames())
            .expressionAttributeValues(
                Map.of(
                    UserDdbTokens.VALUE_LAST_LOGIN_AT, n(now.toEpochMilli()),
                    UserDdbTokens.VALUE_UPDATED_AT, n(now.toEpochMilli())))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      return mapToUser(dynamoDbClient.updateItem(request).attributes());
    } catch (SdkException e) {
      throw e;
    }
  }

  @Override
  public User patch(PatchUserCommand command, Instant now) {
    validator.validatePatchCommand(command, now);

    UpdateItemRequest request = buildPatchRequest(command, now);

    Map<String, AttributeValue> updated = dynamoDbClient.updateItem(request).attributes();
    return mapToUser(updated);
  }

  @Override
  public User patchWithOutbox(PatchUserCommand command, UserOutbox outbox, Instant now) {
    validator.validatePatchCommand(command, now);
    UpdateItemRequest patch = buildPatchRequest(command, now);
    Update update = Update.builder()
        .tableName(table)
        .key(patch.key())
        .updateExpression(patch.updateExpression())
        .conditionExpression(patch.conditionExpression())
        .expressionAttributeNames(patch.expressionAttributeNames())
        .expressionAttributeValues(patch.expressionAttributeValues())
        .build();
    Map<String, AttributeValue> outboxItem = outboxItem(outbox);
    dynamoDbClient.transactWriteItems(TransactWriteItemsRequest.builder()
        .transactItems(
            TransactWriteItem.builder().update(update).build(),
            TransactWriteItem.builder().put(put -> put.tableName(outboxTable).item(outboxItem)
                .conditionExpression(UserDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_OUTBOX_ID)
                .expressionAttributeNames(Map.of(
                    UserDdbTokens.NAME_OUTBOX_ID, UserDdbSchema.OUTBOX_FIELD_ID))).build())
        .build());
    return queryUpdatedUser(command.getSub());
  }

  @Override
  public User patchRole(PatchUserRoleCommand command, Instant now) {
    final String sub = command.getSub();
    final String requestRole = command.getRole();

    validator.validateSub(sub);
    validator.validateRole(requestRole);

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(pk(sub))
            .updateExpression(UserDdbExpressions.UPDATE_SET_ROLE)
            .conditionExpression(UserDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_SUB)
            .expressionAttributeNames(UserDdbExpressions.updateRoleExpressionAttributeNames())
            .expressionAttributeValues(
                Map.of(
                    UserDdbTokens.VALUE_ROLE, s(requestRole),
                    UserDdbTokens.VALUE_UPDATED_AT, n(now.toEpochMilli())))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    Map<String, AttributeValue> updated = dynamoDbClient.updateItem(request).attributes();
    return mapToUser(updated);
  }

  @Override
  public void softDelete(String sub, Instant now) {
    validator.validateSub(sub);

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(pk(sub))
            .updateExpression(UserDdbExpressions.UPDATE_SOFT_DELETE)
            .conditionExpression(UserDdbExpressions.CONDITION_EXISTS_SUB_AND_NOT_DELETED)
            .expressionAttributeNames(UserDdbExpressions.softDeleteExpressionAttributeNames())
            .expressionAttributeValues(
                Map.of(
                    UserDdbTokens.VALUE_TRUE, bool(true),
                    UserDdbTokens.VALUE_FALSE, bool(false),
                    UserDdbTokens.VALUE_WITHDRAWAL_PENDING, s(UserWithdrawalPolicy.PENDING),
                    UserDdbTokens.VALUE_UPDATED_AT, n(now.toEpochMilli())))
            .build();

    dynamoDbClient.updateItem(request);
  }

  @Override
  public void restore(String sub, Instant now) {
    validator.validateSub(sub);

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(pk(sub))
            .updateExpression(UserDdbExpressions.UPDATE_RESTORE)
            .conditionExpression(UserDdbExpressions.CONDITION_RESTORE_WITHIN_WITHDRAWAL_PERIOD)
            .expressionAttributeNames(UserDdbExpressions.restoreExpressionAttributeNames())
            .expressionAttributeValues(
                Map.of(
                    UserDdbTokens.VALUE_TRUE, bool(true),
                    UserDdbTokens.VALUE_FALSE, bool(false),
                    UserDdbTokens.VALUE_WITHDRAWAL_PENDING, s(UserWithdrawalPolicy.PENDING),
                    UserDdbTokens.VALUE_RESTORE_CUTOFF, n(UserWithdrawalPolicy.cutoff(now).toEpochMilli()),
                    UserDdbTokens.VALUE_UPDATED_AT, n(now.toEpochMilli())))
            .build();

    try {
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException e) {
      throw new UserCustomException(UserExceptionCode.WITHDRAWAL_RESTORE_UNAVAILABLE);
    }
  }

  private UpdateItemRequest buildPatchRequest(PatchUserCommand command, Instant now) {
    boolean patchNickname = hasText(command.getNickname());
    boolean patchGender = command.getGender() != null;
    boolean patchPhoneNumber = hasText(command.getPhoneNumber());
    boolean patchAddress = hasText(command.getAddress());
    Map<String, String> names = new HashMap<>(UserDdbExpressions.patchMyInfoExpressionAttributeNames(
        patchNickname, false, patchGender, patchPhoneNumber, patchAddress, false));
    Map<String, AttributeValue> values = new HashMap<>();
    names.put(UserDdbTokens.NAME_SUB, UserDdbSchema.FIELD_SUB);
    values.put(UserDdbTokens.VALUE_UPDATED_AT, n(now.toEpochMilli()));
    if (patchNickname) values.put(UserDdbTokens.VALUE_NICKNAME, s(command.getNickname()));
    if (patchGender) values.put(UserDdbTokens.VALUE_GENDER, s(command.getGender().getCode()));
    if (patchPhoneNumber) values.put(UserDdbTokens.VALUE_PHONE_NUMBER, s(command.getPhoneNumber()));
    if (patchAddress) values.put(UserDdbTokens.VALUE_ADDRESS, s(command.getAddress()));

    return UpdateItemRequest.builder()
        .tableName(table)
        .key(pk(command.getSub()))
        .updateExpression(UserDdbExpressions.buildPatchMyInfoUpdateExpression(
            patchNickname, false, patchGender, patchPhoneNumber, patchAddress, false))
        .conditionExpression(UserDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_SUB)
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .returnValues(ReturnValue.ALL_NEW)
        .build();
  }

  private Map<String, AttributeValue> pk(String sub) {
    Map<String, AttributeValue> key = new HashMap<>();
    key.put(UserDdbSchema.FIELD_SUB, s(sub));
    return key;
  }

  private User mapToUser(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) {
      throw new UserCustomException(UserExceptionCode.NOT_FOUND);
    }

    User user = UserRecordMapper.toDomain(attrs);
    if (user == null || !hasText(user.getSub())) {
      throw new UserCustomException(UserExceptionCode.NOT_FOUND);
    }

    return user;
  }

  private User queryUpdatedUser(String sub) {
    Map<String, AttributeValue> item = dynamoDbClient.getItem(request -> request
        .tableName(table)
        .key(pk(sub))
        .consistentRead(true)).item();
    return mapToUser(item);
  }

  private static Map<String, AttributeValue> outboxItem(UserOutbox outbox) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(UserDdbSchema.OUTBOX_FIELD_ID, s(outbox.getOutboxId()));
    item.put(UserDdbSchema.OUTBOX_FIELD_EVENT_TYPE, s(outbox.getEventType().name()));
    item.put(UserDdbSchema.OUTBOX_FIELD_USER_ID, s(outbox.getUserId()));
    item.put(UserDdbSchema.OUTBOX_FIELD_USER_SUB, s(outbox.getUserSub()));
    item.put(UserDdbSchema.OUTBOX_FIELD_PUB_ID, s(outbox.getPubId()));
    item.put(UserDdbSchema.OUTBOX_FIELD_OWNER_NICKNAME, s(outbox.getOwnerNickname()));
    item.put(UserDdbSchema.OUTBOX_FIELD_OCCURRED_AT, n(outbox.getOccurredAt().toEpochMilli()));
    return item;
  }

  private static void appendTextUpdate(
      String value,
      String nameToken,
      String fieldName,
      String valueToken,
      String assignmentExpression,
      Map<String, String> names,
      Map<String, AttributeValue> values,
      StringBuilder update
  ) {
    if (!hasText(value)) {
      return;
    }

    names.put(nameToken, fieldName);
    values.put(valueToken, s(value));
    update.append(", ").append(assignmentExpression);
  }

  private static boolean hasText(String value) {
    return value != null && !value.isBlank();
  }
}
