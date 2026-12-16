package com.memecommerce.inventory.infra.outbox.export.adapter;

import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.infra.outbox.export.constants.InventoryOutboxDdbConstants;
import com.memecommerce.inventory.infra.outbox.export.entity.InventoryOutbox;
import com.memecommerce.inventory.infra.outbox.export.mapper.InventoryOutboxItemMapper;
import com.memecommerce.inventory.infra.outbox.export.validator.InventoryValidator;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class InventoryOutboxOutboundAdapterV1 {
  private final DynamoDbClient ddb;
  private final String table;
  private final InventoryValidator validator;

  public InventoryOutboxOutboundAdapterV1(
      DynamoDbClient ddb, String table, InventoryValidator validator) {
    if (validator == null) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_OBJECT, "validator");
    }
    validator.validDdb(ddb);
    validator.validTable(table);
    this.ddb = ddb;
    this.table = table;
    this.validator = validator;
  }

  public void putIfAbsent(InventoryOutbox outbox) {
    if (outbox == null) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_OBJECT, "outbox");
    }
    validator.validNow(outbox.getCreatedAt());

    PutItemRequest request =
        PutItemRequest.builder()
            .tableName(table)
            .item(InventoryOutboxItemMapper.toItem(outbox))
            .conditionExpression(InventoryOutboxDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
            .expressionAttributeNames(
                Map.of(
                    InventoryOutboxDdbConstants.NAME_ID,
                    InventoryOutboxDdbConstants.FIELD_ID))
            .build();

    try {
      ddb.putItem(request);
    } catch (ConditionalCheckFailedException ignored) {
      // 1) 동일 이벤트 재시도는 이미 생성된 outbox를 기준으로 후속 처리한다.
    }
  }
}
