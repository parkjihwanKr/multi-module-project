package com.memecommerce.user.infra.repository;

import static com.memecommerce.user.infra.mapper.UserDdbAttributeValues.bool;
import static com.memecommerce.user.infra.mapper.UserDdbAttributeValues.n;
import static com.memecommerce.user.infra.mapper.UserDdbAttributeValues.s;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.infra.constants.UserDdbConstants;
import com.memecommerce.user.infra.mapper.UserRecordMapper;
import com.memecommerce.user.infra.validator.UserValidator;
import com.memecommerce.user.export.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.export.usecase.command.PatchUserCommand;
import com.memecommerce.user.export.usecase.command.PatchUserRoleCommand;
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
      UserValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.validator = validator;
  }

  @Override
  public void create(User user) {
    // 1) 사용자 생성 검증
    final Instant now = user.getCreatedAt();
    validator.validateUser(user);

    // 2) DDB Put 요청 조립
    PutItemRequest request =
        PutItemRequest.builder()
            .tableName(table)
            .item(UserRecordMapper.toCreateItem(user, now))
            .conditionExpression(UserDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_SUB)
            .expressionAttributeNames(
                Map.of(UserDdbConstants.NAME_SUB, UserDdbConstants.FIELD_SUB))
            .build();

    try {
      // 3) 실제 DDB PutItem 요청
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new UserCustomException(UserExceptionCode.CONFLICT);
    }
  }

  @Override
  public User updateLastLoginAt(String sub, Instant now) {
    // 1) Sub 검증
    validator.validateSub(sub);

    // 2) LastLoginAt 갱신 요청 조립
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(pk(sub))
            .updateExpression(UserDdbConstants.UPDATE_LAST_LOGIN_AT)
            .conditionExpression(UserDdbConstants.CONDITION_ATTRIBUTE_EXISTS_SUB)
            .expressionAttributeNames(
                Map.of(
                    UserDdbConstants.NAME_SUB, UserDdbConstants.FIELD_SUB,
                    UserDdbConstants.NAME_LAST_LOGIN_AT, UserDdbConstants.FIELD_LAST_LOGIN_AT,
                    UserDdbConstants.NAME_UPDATED_AT, UserDdbConstants.FIELD_UPDATED_AT))
            .expressionAttributeValues(
                Map.of(
                    UserDdbConstants.VALUE_LAST_LOGIN_AT, n(now.toEpochMilli()),
                    UserDdbConstants.VALUE_UPDATED_AT, n(now.toEpochMilli())))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      // 3) 실제 DDB UpdateItem 요청
      return mapToUser(dynamoDbClient.updateItem(request).attributes());
    } catch (SdkException e) {
      throw e;
    }
  }

  @Override
  public User patch(PatchUserCommand command, Instant now) {
    // 1) 사용자 수정 command 검증
    validator.validatePatchCommand(command, now);

    // 2) 사용자 수정 요청 조립
    UpdateItemRequest request = buildPatchRequest(command, now);

    // 3) 실제 DDB UpdateItem 요청 후 최신 사용자 반환
    Map<String, AttributeValue> updated = dynamoDbClient.updateItem(request).attributes();
    return mapToUser(updated);
  }

  @Override
  public User patchRole(PatchUserRoleCommand command, Instant now) {
    // 0) 상수 선언
    final String sub = command.getSub();
    final String requestRole = command.getRole();

    // 1) 사용자 권한 수정 검증
    validator.validateSub(sub);
    validator.validateRole(requestRole);

    // 2) 사용자 권한 수정 요청 조립
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(pk(sub))
            .updateExpression(UserDdbConstants.UPDATE_SET_ROLE)
            .conditionExpression(UserDdbConstants.CONDITION_ATTRIBUTE_EXISTS_SUB)
            .expressionAttributeNames(
                Map.of(
                    UserDdbConstants.NAME_SUB, UserDdbConstants.FIELD_SUB,
                    UserDdbConstants.NAME_ROLE, UserDdbConstants.FIELD_ROLE,
                    UserDdbConstants.NAME_UPDATED_AT, UserDdbConstants.FIELD_UPDATED_AT))
            .expressionAttributeValues(
                Map.of(
                    UserDdbConstants.VALUE_ROLE, s(requestRole),
                    UserDdbConstants.VALUE_UPDATED_AT, n(now.toEpochMilli())))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    // 3) 실제 DDB UpdateItem 요청 후 최신 사용자 반환
    Map<String, AttributeValue> updated = dynamoDbClient.updateItem(request).attributes();
    return mapToUser(updated);
  }

  @Override
  public void softDelete(String sub, Instant now) {
    // 1) Sub 검증
    validator.validateSub(sub);

    // 2) UserItemRequest 조립
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(pk(sub))
            .updateExpression(UserDdbConstants.UPDATE_SOFT_DELETE)
            .conditionExpression(UserDdbConstants.CONDITION_EXISTS_SUB_AND_NOT_DELETED)
            .expressionAttributeNames(
                Map.of(
                    UserDdbConstants.NAME_SUB, UserDdbConstants.FIELD_SUB,
                    UserDdbConstants.NAME_DELETED, UserDdbConstants.FIELD_DELETED,
                    UserDdbConstants.NAME_UPDATED_AT, UserDdbConstants.FIELD_UPDATED_AT))
            .expressionAttributeValues(
                Map.of(
                    UserDdbConstants.VALUE_TRUE, bool(true),
                    UserDdbConstants.VALUE_FALSE, bool(false),
                    UserDdbConstants.VALUE_UPDATED_AT, n(now.toEpochMilli())))
            .build();

    // 3) SoftDelete 요청
    dynamoDbClient.updateItem(request);
  }

  @Override
  public void restore(String sub, Instant now) {
    // 1) Sub 검증
    validator.validateSub(sub);

    // 2) UserItemRequest 조립
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(pk(sub))
            .updateExpression(UserDdbConstants.UPDATE_RESTORE)
            .conditionExpression(UserDdbConstants.CONDITION_EXISTS_SUB_AND_DELETED)
            .expressionAttributeNames(
                Map.of(
                    UserDdbConstants.NAME_SUB, UserDdbConstants.FIELD_SUB,
                    UserDdbConstants.NAME_DELETED, UserDdbConstants.FIELD_DELETED,
                    UserDdbConstants.NAME_UPDATED_AT, UserDdbConstants.FIELD_UPDATED_AT))
            .expressionAttributeValues(
                Map.of(
                    UserDdbConstants.VALUE_TRUE, bool(true),
                    UserDdbConstants.VALUE_FALSE, bool(false),
                    UserDdbConstants.VALUE_UPDATED_AT, n(now.toEpochMilli())))
            .build();

    // 3) Restore 요청
    dynamoDbClient.updateItem(request);
  }

  private UpdateItemRequest buildPatchRequest(PatchUserCommand command, Instant now) {
    // 1) 동적 UpdateExpression 구성 요소 생성
    Map<String, String> names = new HashMap<>();
    Map<String, AttributeValue> values = new HashMap<>();
    StringBuilder update = new StringBuilder(UserDdbConstants.UPDATE_SET_UPDATED_AT);

    // 2) 기본 수정 필드 설정
    names.put(UserDdbConstants.NAME_SUB, UserDdbConstants.FIELD_SUB);
    names.put(UserDdbConstants.NAME_UPDATED_AT, UserDdbConstants.FIELD_UPDATED_AT);
    values.put(UserDdbConstants.VALUE_UPDATED_AT, n(now.toEpochMilli()));

    // 3) 요청 값이 있는 필드만 UpdateExpression에 추가
    appendTextUpdate(
        command.getNickname(),
        UserDdbConstants.NAME_NICKNAME,
        UserDdbConstants.FIELD_NICKNAME,
        UserDdbConstants.VALUE_NICKNAME,
        UserDdbConstants.UPDATE_ASSIGN_NICKNAME,
        names,
        values,
        update);
    appendTextUpdate(
        command.getName(),
        UserDdbConstants.NAME_NAME,
        UserDdbConstants.FIELD_NAME,
        UserDdbConstants.VALUE_NAME,
        UserDdbConstants.UPDATE_ASSIGN_NAME,
        names,
        values,
        update);
    appendTextUpdate(
        command.getGender() == null ? null : command.getGender().getCode(),
        UserDdbConstants.NAME_GENDER,
        UserDdbConstants.FIELD_GENDER,
        UserDdbConstants.VALUE_GENDER,
        UserDdbConstants.UPDATE_ASSIGN_GENDER,
        names,
        values,
        update);
    appendTextUpdate(
        command.getPhoneNumber(),
        UserDdbConstants.NAME_PHONE_NUMBER,
        UserDdbConstants.FIELD_PHONE_NUMBER,
        UserDdbConstants.VALUE_PHONE_NUMBER,
        UserDdbConstants.UPDATE_ASSIGN_PHONE_NUMBER,
        names,
        values,
        update);
    appendTextUpdate(
        command.getAddress(),
        UserDdbConstants.NAME_ADDRESS,
        UserDdbConstants.FIELD_ADDRESS,
        UserDdbConstants.VALUE_ADDRESS,
        UserDdbConstants.UPDATE_ASSIGN_ADDRESS,
        names,
        values,
        update);
    appendTextUpdate(
        command.getEmail(),
        UserDdbConstants.NAME_EMAIL,
        UserDdbConstants.FIELD_EMAIL,
        UserDdbConstants.VALUE_EMAIL,
        UserDdbConstants.UPDATE_ASSIGN_EMAIL,
        names,
        values,
        update);

    // 4) 사용자 수정 요청 반환
    return UpdateItemRequest.builder()
        .tableName(table)
        .key(pk(command.getSub()))
        .updateExpression(update.toString())
        .conditionExpression(UserDdbConstants.CONDITION_ATTRIBUTE_EXISTS_SUB)
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .returnValues(ReturnValue.ALL_NEW)
        .build();
  }

  private Map<String, AttributeValue> pk(String sub) {
    Map<String, AttributeValue> key = new HashMap<>();
    key.put(UserDdbConstants.FIELD_SUB, s(sub));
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
      StringBuilder update) {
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
