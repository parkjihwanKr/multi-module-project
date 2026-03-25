package com.memecommerce.user.infra.repository;

import static software.amazon.awssdk.services.dynamodb.model.AttributeValue.builder;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.infra.constants.UserConstants;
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
        .key(Map.of(UserConstants.SUB, s(user.getSub())))
        .updateExpression("SET #lastLoginAt = :lastLoginAt, #updatedAt = :updatedAt")
        .conditionExpression("attribute_exists(#sub)")
        .expressionAttributeNames(Map.of(
            "#sub", UserConstants.SUB,
            "#lastLoginAt", UserConstants.LAST_LOGIN_AT,
            "#updatedAt", UserConstants.UPDATED_AT
        ))
        .expressionAttributeValues(Map.of(
            ":lastLoginAt", n(now.toEpochMilli()),
            ":updatedAt", n(now.toEpochMilli())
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

    names.put("#sub", UserConstants.SUB);
    names.put("#updatedAt", UserConstants.UPDATED_AT);
    values.put(":updatedAt", n(query.getUpdatedAt().toEpochMilli()));

    if (hasText(query.getNickname())) {
      names.put("#nickname", UserConstants.NICKNAME);
      values.put(":nickname", s(query.getNickname()));
      update.append(", #nickname = :nickname");
    }

    if (hasText(query.getPhoneNumber())) {
      names.put("#phoneNumber", UserConstants.PHONE_NUMBER);
      values.put(":phoneNumber", s(query.getPhoneNumber()));
      update.append(", #phoneNumber = :phoneNumber");
    }

    if (hasText(query.getAddress())) {
      names.put("#address", UserConstants.ADDRESS);
      values.put(":address", s(query.getAddress()));
      update.append(", #address = :address");
    }

    if (hasText(query.getEmail())) {
      names.put("#email", UserConstants.EMAIL);
      values.put(":email", s(query.getEmail()));
      update.append(", #email = :email");
    }

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(tableName)
        .key(Map.of(UserConstants.SUB, s(query.getSub())))
        .updateExpression(update.toString())
        .conditionExpression("attribute_exists(#sub)")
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
        .key(Map.of(UserConstants.SUB, s(sub)))
        .updateExpression("SET #role = :role, #updatedAt = :updatedAt")
        .conditionExpression("attribute_exists(#sub)")
        .expressionAttributeNames(Map.of(
            "#sub", UserConstants.SUB,
            "#role", UserConstants.ROLE,
            "#updatedAt", UserConstants.UPDATED_AT
        ))
        .expressionAttributeValues(Map.of(
            ":role", s(requestRole),
            ":updatedAt", n(Instant.now().toEpochMilli())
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
    item.put(UserConstants.SUB, s(user.getSub()));
    putIfHasText(item, UserConstants.EMAIL, user.getEmail());
    putIfHasText(item, UserConstants.PROVIDER_NAME, user.getProvider());
    putIfHasText(item, UserConstants.NICKNAME, user.getNickname());
    putIfHasText(item, UserConstants.PHONE_NUMBER, user.getPhoneNumber());
    putIfHasText(item, UserConstants.ADDRESS, user.getAddress());
    putIfHasText(item, UserConstants.ROLE, user.getRole().getAuthority());
    putIfHasText(item, UserConstants.PUB_ID, user.getPubId());

    if (user.getLastLoginAt() != null) {
      item.put(UserConstants.LAST_LOGIN_AT, n(user.getLastLoginAt().toEpochMilli()));
    }

    item.put(UserConstants.CREATED_AT, n(createdAt.toEpochMilli()));
    item.put(UserConstants.UPDATED_AT, n(updatedAt.toEpochMilli()));

    dynamoDb.putItem(r -> r
        .tableName(tableName)
        .item(item)
        .conditionExpression("attribute_not_exists(#sub)")
        .expressionAttributeNames(Map.of("#sub", UserConstants.SUB)));
  }

  private User mapToUser(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) {
      throw new UserCustomException(UserExceptionCode.NOT_FOUND);
    }

    String sub = getS(attrs, UserConstants.SUB);
    if (!hasText(sub)) {
      throw new UserCustomException(UserExceptionCode.NOT_FOUND);
    }

    return User.builder()
        .sub(sub)
        .email(getS(attrs, UserConstants.EMAIL))
        .provider(getS(attrs, UserConstants.PROVIDER_NAME))
        .nickname(getS(attrs, UserConstants.NICKNAME))
        .phoneNumber(getS(attrs, UserConstants.PHONE_NUMBER))
        .address(getS(attrs, UserConstants.ADDRESS))
        .role(Role.fromAuthority(getS(attrs, UserConstants.ROLE)))
        .pubId(getS(attrs, UserConstants.PUB_ID))
        .lastLoginAt(getInstant(attrs, UserConstants.LAST_LOGIN_AT))
        .createdAt(getInstant(attrs, UserConstants.CREATED_AT))
        .updatedAt(getInstant(attrs, UserConstants.UPDATED_AT))
        .build();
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