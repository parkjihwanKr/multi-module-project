package com.memecommerce.promotion.infra.ddb.repository;

import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.ddb.constants.PromotionOutboxDdbExpressions;
import com.memecommerce.promotion.infra.ddb.mapper.PromotionOutboxItemMapper;
import com.memecommerce.promotion.infra.ddb.outbox.PromotionOutbox;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class PromotionOutboxDdbAdapterV1 {
  private final DynamoDbClient ddb;
  private final String table;

  public PromotionOutboxDdbAdapterV1(DynamoDbClient ddb, String table) {
    this.ddb = requireDynamoDbClient(ddb);
    this.table = requireTable(table);
  }

  public void putIfAbsent(PromotionOutbox outbox) {
    if (outbox == null) {
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_FIELDS, "outbox");
    }

    PutItemRequest request = PutItemRequest.builder()
        .tableName(table)
        .item(PromotionOutboxItemMapper.toItem(outbox))
        .conditionExpression(PromotionOutboxDdbExpressions.conditionAttributeNotExistsId())
        .expressionAttributeNames(PromotionOutboxDdbExpressions.namesForId())
        .build();

    try {
      ddb.putItem(request);
    } catch (ConditionalCheckFailedException ignored) {
      // 1) 동일 주문의 promotion outbox 재시도는 이미 생성된 항목을 기준으로 계속 처리한다.
    }
  }

  private static String requireTable(String table) {
    if (table == null || table.isBlank()) {
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_TABLE, "table");
    }
    return table;
  }

  private static DynamoDbClient requireDynamoDbClient(DynamoDbClient ddb) {
    if (ddb == null) {
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_DDB_CLIENT, "ddbClient");
    }
    return ddb;
  }
}
