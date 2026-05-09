package com.memecommerce.promotion.infra.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.constants.PromotionDdbConstants;
import com.memecommerce.promotion.infra.mapper.PromotionItemMapper;
import com.memecommerce.promotion.port.repository.PromotionQueryRepositoryV1;
import com.memecommerce.promotion.port.usecase.query.GetPromotionListQuery;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;

public class PromotionQueryRepositoryImplV1 implements PromotionQueryRepositoryV1 {
  private final String table;
  private final DynamoDbClient dynamoDbClient;

  public PromotionQueryRepositoryImplV1(String table, DynamoDbClient dynamoDbClient) {
    if (table == null || table.isBlank()) {
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_TABLE);
    }
    if (dynamoDbClient == null) {
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_DDB_CLIENT);
    }
    this.table = table;
    this.dynamoDbClient = dynamoDbClient;
  }

  @Override
  public Optional<Promotion> getById(String id) {
    if (id == null || id.isBlank()) return Optional.empty();

    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(Map.of(PromotionDdbConstants.FIELD_ID, stringAttr(id)))
                    .build())
            .item();

    if (item == null || item.isEmpty()) return Optional.empty();

    return Optional.of(PromotionItemMapper.toDomain(item));
  }

  @Override
  public List<Promotion> getList(GetPromotionListQuery query) {
    return List.of();
  }

  private static AttributeValue stringAttr(String value) {
    return AttributeValue.builder().s(value).build();
  }
}
