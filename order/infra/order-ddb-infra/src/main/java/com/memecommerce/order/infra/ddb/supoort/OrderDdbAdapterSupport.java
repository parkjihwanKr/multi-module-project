package com.memecommerce.order.infra.ddb.supoort;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class OrderDdbAdapterSupport {
  private OrderDdbAdapterSupport() {}

  public static String requireTable(String table) {
    if (table == null || table.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    return table;
  }

  public static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    return dynamoDbClient;
  }

  public static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }
    return Map.of(OrderDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }
}
