package com.memecommerce.user.infra.repository;

import static com.memecommerce.user.infra.ddb.mapper.UserDdbAttributeValues.bool;
import static com.memecommerce.user.infra.ddb.mapper.UserDdbAttributeValues.n;
import static com.memecommerce.user.infra.ddb.mapper.UserDdbAttributeValues.s;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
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

public class UserAtomicRepositoryImplV1 implements UserAtomicRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final UserValidator validator;

  public UserAtomicRepositoryImplV1(
      DynamoDbClient dynamoDbClient,
      String table,
      UserValidator validator
  ) {
    this.dynamoDbClient = UserRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = UserRepositorySupport.requireTable(table);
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
            .conditionExpression(UserDdbExpressions.CONDITION_EXISTS_SUB_AND_DELETED)
            .expressionAttributeNames(UserDdbExpressions.restoreExpressionAttributeNames())
            .expressionAttributeValues(
                Map.of(
                    UserDdbTokens.VALUE_TRUE, bool(true),
                    UserDdbTokens.VALUE_FALSE, bool(false),
                    UserDdbTokens.VALUE_UPDATED_AT, n(now.toEpochMilli())))
            .build();

    dynamoDbClient.updateItem(request);
  }

  private UpdateItemRequest buildPatchRequest(PatchUserCommand command, Instant now) {
    Map<String, String> names = new HashMap<>();
    Map<String, AttributeValue> values = new HashMap<>();
    StringBuilder update = new StringBuilder(UserDdbExpressions.UPDATE_SET_UPDATED_AT);

    names.put(UserDdbTokens.NAME_SUB, UserDdbSchema.FIELD_SUB);
    names.put(UserDdbTokens.NAME_UPDATED_AT, UserDdbSchema.FIELD_UPDATED_AT);
    values.put(UserDdbTokens.VALUE_UPDATED_AT, n(now.toEpochMilli()));

    appendTextUpdate(
        command.getNickname(),
        UserDdbTokens.NAME_NICKNAME,
        UserDdbSchema.FIELD_NICKNAME,
        UserDdbTokens.VALUE_NICKNAME,
        UserDdbExpressions.UPDATE_ASSIGN_NICKNAME,
        names,
        values,
        update);

    appendTextUpdate(
        command.getName(),
        UserDdbTokens.NAME_NAME,
        UserDdbSchema.FIELD_NAME,
        UserDdbTokens.VALUE_NAME,
        UserDdbExpressions.UPDATE_ASSIGN_NAME,
        names,
        values,
        update);

    appendTextUpdate(
        command.getGender() == null ? null : command.getGender().getCode(),
        UserDdbTokens.NAME_GENDER,
        UserDdbSchema.FIELD_GENDER,
        UserDdbTokens.VALUE_GENDER,
        UserDdbExpressions.UPDATE_ASSIGN_GENDER,
        names,
        values,
        update);

    appendTextUpdate(
        command.getPhoneNumber(),
        UserDdbTokens.NAME_PHONE_NUMBER,
        UserDdbSchema.FIELD_PHONE_NUMBER,
        UserDdbTokens.VALUE_PHONE_NUMBER,
        UserDdbExpressions.UPDATE_ASSIGN_PHONE_NUMBER,
        names,
        values,
        update);

    appendTextUpdate(
        command.getAddress(),
        UserDdbTokens.NAME_ADDRESS,
        UserDdbSchema.FIELD_ADDRESS,
        UserDdbTokens.VALUE_ADDRESS,
        UserDdbExpressions.UPDATE_ASSIGN_ADDRESS,
        names,
        values,
        update);

    appendTextUpdate(
        command.getEmail(),
        UserDdbTokens.NAME_EMAIL,
        UserDdbSchema.FIELD_EMAIL,
        UserDdbTokens.VALUE_EMAIL,
        UserDdbExpressions.UPDATE_ASSIGN_EMAIL,
        names,
        values,
        update);

    return UpdateItemRequest.builder()
        .tableName(table)
        .key(pk(command.getSub()))
        .updateExpression(update.toString())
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