package com.memecommerce.order.infra.stream.event.mapper;

import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;

public final class OrderStorageScopeDdbRequestMapper {
  private OrderStorageScopeDdbRequestMapper() {}
  public static GetItemRequest getScope(String table, String id) {
    return GetItemRequest.builder().tableName(table).key(Map.of(OrderDdbSchema.FIELD_ID, AttributeValue.fromS(id)))
        .projectionExpression(OrderDdbExpressions.PROJECTION_GET_SCOPE).consistentRead(true).build();
  }
}
