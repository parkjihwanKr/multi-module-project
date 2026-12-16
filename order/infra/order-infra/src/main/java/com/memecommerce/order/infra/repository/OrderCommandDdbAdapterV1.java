package com.memecommerce.order.infra.repository;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.supoort.OrderDdbAdapterSupport;
import com.memecommerce.order.infra.mapper.OrderCommandDdbRequestMapper;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import java.time.Instant;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class OrderCommandDdbAdapterV1 {

  private final String tableName;
  private final DynamoDbClient dynamoDbClient;
  private final OrderValidator validator;

  public OrderCommandDdbAdapterV1(
      String tableName, DynamoDbClient dynamoDbClient, OrderValidator validator) {
    this.tableName = OrderDdbAdapterSupport.requireTable(tableName);
    this.dynamoDbClient = OrderDdbAdapterSupport.requireDynamoDbClient(dynamoDbClient);
    if (validator == null) throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    this.validator = validator;
  }

  public void softDeleteOrRestore(DeleteRestoreCommand command, Instant now) {
    validator.validateDeleteOrRestore(command, now);

    try {
      dynamoDbClient.updateItem(OrderCommandDdbRequestMapper.buildDeleteRestoreRequest(
          command,
          now,
          this.tableName));
    } catch (Exception ex) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

}
