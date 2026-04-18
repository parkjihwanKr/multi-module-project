package com.memecommerce.user.infra.repository;

import static software.amazon.awssdk.services.dynamodb.model.AttributeValue.builder;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.infra.constants.UserDdbConstants;
import com.memecommerce.user.infra.mapper.UserRecordMapper;
import com.memecommerce.user.port.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.port.usecase.general.query.PatchUserQuery;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

@RequiredArgsConstructor
public class UserAtomicRepositoryImplV1 implements UserAtomicRepositoryV1 {

  private final DynamoDbClient dynamoDb;
  private final String tableName;

  @Override
  public void updateLastLoginAt(User user) {
    Objects.requireNonNull(user, "user must not be null");
    assertSub(user.getSub());

    Instant now = firstNonNull(user.getLastLoginAt(), user.getUpdatedAt(), Instant.now());

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(tableName)
        .key(Map.of(UserDdbConstants.FIELD_SUB, s(user.getSub())))
        .updateExpression(UserDdbConstants.UPDATE_LAST_LOGIN_AT)
        .conditionExpression(UserDdbConstants.CONDITION_ATTRIBUTE_EXISTS_SUB)
        .expressionAttributeNames(Map.of(
            UserDdbConstants.NAME_SUB, UserDdbConstants.FIELD_SUB,
            UserDdbConstants.NAME_LAST_LOGIN_AT, UserDdbConstants.FIELD_LAST_LOGIN_AT,
            UserDdbConstants.NAME_UPDATED_AT, UserDdbConstants.FIELD_UPDATED_AT
        ))
        .expressionAttributeValues(Map.of(
            UserDdbConstants.VALUE_LAST_LOGIN_AT, n(now.toEpochMilli()),
            UserDdbConstants.VALUE_UPDATED_AT, n(now.toEpochMilli())
        ))
        .build();

    try {
      dynamoDb.updateItem(request);
    } catch (SdkException e) {
      throw e;
    }
  }

  @Override
  public User patch(PatchUserQuery query) {
    Objects.requireNonNull(query, "query must not be null");
    assertSub(query.getSub());

    Map<String, String> names = new HashMap<>();
    Map<String, AttributeValue> values = new HashMap<>();
    StringBuilder update = new StringBuilder("SET #updatedAt = :updatedAt");

    names.put(UserDdbConstants.NAME_SUB, UserDdbConstants.FIELD_SUB);
    names.put(UserDdbConstants.NAME_UPDATED_AT, UserDdbConstants.FIELD_UPDATED_AT);
    values.put(UserDdbConstants.VALUE_UPDATED_AT, n(query.getUpdatedAt().toEpochMilli()));

    if (hasText(query.getNickname())) {
      names.put(UserDdbConstants.NAME_NICKNAME, UserDdbConstants.FIELD_NICKNAME);
      values.put(UserDdbConstants.VALUE_NICKNAME, s(query.getNickname()));
      update.append(", ").append(UserDdbConstants.NAME_NICKNAME).append(" = ").append(UserDdbConstants.VALUE_NICKNAME);
    }

    if (hasText(query.getPhoneNumber())) {
      names.put(UserDdbConstants.NAME_PHONE_NUMBER, UserDdbConstants.FIELD_PHONE_NUMBER);
      values.put(UserDdbConstants.VALUE_PHONE_NUMBER, s(query.getPhoneNumber()));
      update.append(", ").append(UserDdbConstants.NAME_PHONE_NUMBER).append(" = ").append(UserDdbConstants.VALUE_PHONE_NUMBER);
    }

    if (hasText(query.getAddress())) {
      names.put(UserDdbConstants.NAME_ADDRESS, UserDdbConstants.FIELD_ADDRESS);
      values.put(UserDdbConstants.VALUE_ADDRESS, s(query.getAddress()));
      update.append(", ").append(UserDdbConstants.NAME_ADDRESS).append(" = ").append(UserDdbConstants.VALUE_ADDRESS);
    }

    if (hasText(query.getEmail())) {
      names.put(UserDdbConstants.NAME_EMAIL, UserDdbConstants.FIELD_EMAIL);
      values.put(UserDdbConstants.VALUE_EMAIL, s(query.getEmail()));
      update.append(", ").append(UserDdbConstants.NAME_EMAIL).append(" = ").append(UserDdbConstants.VALUE_EMAIL);
    }

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(tableName)
        .key(Map.of(UserDdbConstants.FIELD_SUB, s(query.getSub())))
        .updateExpression(update.toString())
        .conditionExpression(UserDdbConstants.CONDITION_ATTRIBUTE_EXISTS_SUB)
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    Map<String, AttributeValue> updated = dynamoDb.updateItem(request).attributes();
    return mapToUser(updated);
  }

  @Override
  public User patchRoleAndReturn(String sub, String requestRole) {
    assertSub(sub);
    ValidationAssert.requireNonBlank("requestRole", requestRole);

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(tableName)
        .key(Map.of(UserDdbConstants.FIELD_SUB, s(sub)))
        .updateExpression("SET #role = :role, #updatedAt = :updatedAt")
        .conditionExpression(UserDdbConstants.CONDITION_ATTRIBUTE_EXISTS_SUB)
        .expressionAttributeNames(Map.of(
            UserDdbConstants.NAME_SUB, UserDdbConstants.FIELD_SUB,
            UserDdbConstants.NAME_ROLE, UserDdbConstants.FIELD_ROLE,
            UserDdbConstants.NAME_UPDATED_AT, UserDdbConstants.FIELD_UPDATED_AT
        ))
        .expressionAttributeValues(Map.of(
            UserDdbConstants.VALUE_ROLE, s(requestRole),
            UserDdbConstants.VALUE_UPDATED_AT, n(Instant.now().toEpochMilli())
        ))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    Map<String, AttributeValue> updated = dynamoDb.updateItem(request).attributes();
    return mapToUser(updated);
  }

  @Override
  public void save(User user) {
    Objects.requireNonNull(user, "user must not be null");
    assertSub(user.getSub());

    Instant createdAt = firstNonNull(user.getCreatedAt(), Instant.now());
    Instant updatedAt = firstNonNull(user.getUpdatedAt(), createdAt);

    Map<String, AttributeValue> item = new HashMap<>();
    item.put(UserDdbConstants.FIELD_SUB, s(user.getSub()));
    putIfHasText(item, UserDdbConstants.FIELD_EMAIL, user.getEmail());
    putIfHasText(item, UserDdbConstants.FIELD_PROVIDER_NAME, user.getProvider());
    putIfHasText(item, UserDdbConstants.FIELD_NICKNAME, user.getNickname());
    putIfHasText(item, UserDdbConstants.FIELD_PHONE_NUMBER, user.getPhoneNumber());
    putIfHasText(item, UserDdbConstants.FIELD_ADDRESS, user.getAddress());
    putIfHasText(item, UserDdbConstants.FIELD_ROLE, user.getRole().getAuthority());
    putIfHasText(item, UserDdbConstants.FIELD_PUB_ID, user.getPubId());

    if (user.getLastLoginAt() != null) {
      item.put(UserDdbConstants.FIELD_LAST_LOGIN_AT, n(user.getLastLoginAt().toEpochMilli()));
    }

    item.put(UserDdbConstants.FIELD_CREATED_AT, n(createdAt.toEpochMilli()));
    item.put(UserDdbConstants.FIELD_UPDATED_AT, n(updatedAt.toEpochMilli()));

    dynamoDb.putItem(r -> r
        .tableName(tableName)
        .item(item)
        .conditionExpression("attribute_not_exists(#sub)")
        .expressionAttributeNames(Map.of(UserDdbConstants.NAME_SUB, UserDdbConstants.FIELD_SUB)));
  }

  private User mapToUser(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) {
      throw new UserCustomException(UserExceptionCode.NOT_FOUND);
    }

    String sub = getS(attrs, UserDdbConstants.FIELD_SUB);
    if (!hasText(sub)) {
      throw new UserCustomException(UserExceptionCode.NOT_FOUND);
    }

    return UserRecordMapper.toDomain(attrs);
  }

  private static void assertSub(String sub) {
    ValidationAssert.requireNonBlank("sub", sub);
  }

  private static AttributeValue s(String value) {
    return builder().s(value).build();
  }

  private static AttributeValue n(long value) {
    return builder().n(Long.toString(value)).build();
  }

  private static void putIfHasText(Map<String, AttributeValue> item, String key, String value) {
    if (hasText(value)) {
      item.put(key, s(value));
    }
  }

  private static boolean hasText(String value) {
    return value != null && !value.isBlank();
  }

  private static String getS(Map<String, AttributeValue> attrs, String key) {
    AttributeValue value = attrs.get(key);
    if (value == null || value.s() == null || value.s().isBlank()) {
      return null;
    }
    return value.s();
  }

  private static Instant getInstant(Map<String, AttributeValue> attrs, String key) {
    AttributeValue value = attrs.get(key);
    if (value == null || value.n() == null || value.n().isBlank()) {
      return null;
    }
    return Instant.ofEpochMilli(Long.parseLong(value.n()));
  }

  @SafeVarargs
  private static <T> T firstNonNull(T... values) {
    for (T value : values) {
      if (value != null) {
        return value;
      }
    }
    return null;
  }
}
