package com.memecommerce.order.infra.mapper;

import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.ddb.supoort.OrderDdbAdapterSupport;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class OrderCommandDdbRequestMapper {
  private OrderCommandDdbRequestMapper() {}

  public static UpdateItemRequest buildDeleteRestoreRequest(
      DeleteRestoreCommand command,
      Instant now,
      String configuredTableName) {
    Map<String, String> names = new HashMap<>();
    names.put(OrderDdbTokens.NAME_DELETED_AT, OrderDdbSchema.FIELD_DELETED_AT);
    names.put(OrderDdbTokens.NAME_IS_DELETED, OrderDdbSchema.FIELD_IS_DELETED);
    names.put(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS);
    names.put(OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT);
    names.put(OrderDdbTokens.NAME_VER, OrderDdbSchema.FIELD_VER);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
        OrderDdbTokens.VALUE_UPDATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    values.put(OrderDdbTokens.VALUE_FLAG, AttributeValue.fromBool(command.isFlag()));
    values.put(OrderDdbTokens.VALUE_EXPECTED_FLAG, AttributeValue.fromBool(!command.isFlag()));
    values.put(
        OrderDdbTokens.VALUE_EXPECTED_VER,
        AttributeValue.fromN(Long.toString(command.getExpectedVer())));
    values.put(
        OrderDdbTokens.VALUE_CONFIRMED, AttributeValue.fromS(OrderStatus.CONFIRMED.getCode()));
    values.put(
        OrderDdbTokens.VALUE_CANCELLED, AttributeValue.fromS(OrderStatus.CANCELLED.getCode()));
    values.put(OrderDdbTokens.VALUE_REFUNDED, AttributeValue.fromS(OrderStatus.REFUNDED.getCode()));
    values.put(OrderDdbTokens.VALUE_REJECTED, AttributeValue.fromS(OrderStatus.REJECTED.getCode()));
    values.put(OrderDdbTokens.VALUE_VER_INCREMENT, AttributeValue.fromN("1"));

    UpdateItemRequest.Builder builder =
        UpdateItemRequest.builder()
            .tableName(configuredTableName)
            .key(OrderDdbAdapterSupport.pk(command.getId()))
            .expressionAttributeNames(names)
            .expressionAttributeValues(values);

    if (command.isFlag()) {
      values.put(
          OrderDdbTokens.VALUE_DELETED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())));
      builder.conditionExpression(
          OrderDdbExpressions.CONDITION_SOFT_DELETE_ALLOWED
              + OrderDdbExpressions.OP_AND
              + OrderDdbExpressions.CONDITION_MARK_DELETED_ALLOWED
              + OrderDdbExpressions.OP_AND
              + OrderDdbExpressions.CONDITION_VERSION_MATCH);
      builder.updateExpression(OrderDdbExpressions.UPDATE_SET_SOFT_DELETE_FIELDS);
    } else {
      builder.conditionExpression(
          OrderDdbExpressions.CONDITION_RESTORE_ALLOWED
              + OrderDdbExpressions.OP_AND
              + OrderDdbExpressions.CONDITION_VERSION_MATCH);
      builder.updateExpression(OrderDdbExpressions.UPDATE_RESTORE_FIELDS);
    }

    return builder.build();
  }
}
