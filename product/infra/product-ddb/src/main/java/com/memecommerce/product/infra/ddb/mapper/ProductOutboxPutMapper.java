package com.memecommerce.product.infra.ddb.mapper;

import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.infra.ddb.outbox.ProductOutbox;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;

public final class ProductOutboxPutMapper {
  public static final String FIELD_ID = "id";
  public static final String FIELD_EVENT_TYPE = "eventType";
  public static final String FIELD_PRODUCT_ID = "productId";
  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_PRODUCT_NAME = "productName";
  public static final String FIELD_OWNER_NICKNAME = "ownerNickname";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_RETRY_COUNT = "retryCount";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";

  private static final String NAME_ID = "#id";
  private static final String CONDITION_NOT_EXISTS_ID = "attribute_not_exists(#id)";

  private ProductOutboxPutMapper() {}

  public static Put buildPut(String tableName, ProductOutbox outbox) {
    requireText("tableName", tableName);
    if (outbox == null) {
      throw ProductCustomException.invalidArgument("outbox must not be null");
    }

    Map<String, AttributeValue> item = new HashMap<>();
    item.put(FIELD_ID, AttributeValue.fromS(outbox.getId()));
    item.put(FIELD_EVENT_TYPE, AttributeValue.fromS(outbox.getEventType()));
    item.put(FIELD_PRODUCT_ID, AttributeValue.fromS(outbox.getProductId()));
    item.put(FIELD_USER_SUB, AttributeValue.fromS(outbox.getUserSub()));
    item.put(FIELD_PRODUCT_NAME, AttributeValue.fromS(outbox.getProductName()));
    item.put(FIELD_OWNER_NICKNAME, AttributeValue.fromS(outbox.getOwnerNickname()));
    item.put(FIELD_STATUS, AttributeValue.fromS(outbox.getStatus()));
    item.put(FIELD_RETRY_COUNT, AttributeValue.fromN(Integer.toString(outbox.getRetryCount())));
    item.put(
        FIELD_CREATED_AT,
        AttributeValue.fromN(Long.toString(outbox.getCreatedAt().toEpochMilli())));
    item.put(
        FIELD_UPDATED_AT,
        AttributeValue.fromN(Long.toString(outbox.getUpdatedAt().toEpochMilli())));

    return Put.builder()
        .tableName(tableName)
        .item(item)
        .conditionExpression(CONDITION_NOT_EXISTS_ID)
        .expressionAttributeNames(Map.of(NAME_ID, FIELD_ID))
        .build();
  }

  private static void requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw ProductCustomException.invalidArgument(fieldName + " must not be blank");
    }
  }
}
