package com.memecommerce.promotion.infra.export.repository;

import com.memecommerce.promotion.domain.entity.PromotionSummary;
import com.memecommerce.promotion.infra.ddb.mapper.PromotionSummaryMapper;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;

public class PromotionOutboundDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public PromotionOutboundDdbAdapterV1(DynamoDbClient dynamoDbClient, String table) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
  }

  public Optional<PromotionSummary> getSummaryBySub(String sub) {
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(Map.of(
                        PromotionDdbSchema.FIELD_ID,
                        stringAttr(PromotionSummary.idOf(sub))))
                    .consistentRead(true)
                    .build())
            .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    return Optional.ofNullable(PromotionSummaryMapper.toDomain(item));
  }

  private static AttributeValue stringAttr(String value) {
    // 1) 문자열 값을 DynamoDB AttributeValue로 변환한다.
    return AttributeValue.builder().s(value).build();
  }
}
