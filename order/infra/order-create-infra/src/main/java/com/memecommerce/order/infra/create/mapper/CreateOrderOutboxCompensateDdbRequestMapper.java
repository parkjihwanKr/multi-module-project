package com.memecommerce.order.infra.create.mapper;

import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class CreateOrderOutboxCompensateDdbRequestMapper {
  private CreateOrderOutboxCompensateDdbRequestMapper() {}

  public static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  public static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  public static PutItemRequest buildPutOutboxPutItem(
      String configuredOrderOutboxTable,
      Map<String,AttributeValue> item) {
    return PutItemRequest.builder()
              .tableName(configuredOrderOutboxTable)
              .item(item)
              .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
              .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
              .build();
  }
}
