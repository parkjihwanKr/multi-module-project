package com.memecommerce.product.infra.repository;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.constants.ProductDdbExpressions;
import com.memecommerce.product.infra.constants.ProductDdbSchema;
import com.memecommerce.product.infra.mapper.ProductItemMapper;
import com.memecommerce.product.infra.validator.ProductValidator;
import com.memecommerce.product.port.repository.ProductQueryRepositoryV1;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

public class ProductQueryRepositoryImplV1 implements ProductQueryRepositoryV1 {

  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final ProductValidator validator;

  public ProductQueryRepositoryImplV1(
      String table,
      DynamoDbClient dynamoDbClient,
      ProductValidator validator
  ) {
    this.table = ProductRepositorySupport.requireTable(table);
    this.dynamoDbClient = ProductRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.validator = validator;
  }

  @Override
  public Optional<Product> findById(String productId) {
    // 1) 상품 id 검증
    validator.requireNonBlank("productId", productId);

    // 2) PK 기반 상품 단건 조회
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(ProductRepositorySupport.pk(productId))
                    .build())
            .item();

    // 3) 조회 결과가 없으면 Optional.empty 반환
    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    // 4) DynamoDB item을 Product 도메인으로 변환
    return Optional.of(ProductItemMapper.toDomain(item));
  }

  @Override
  public void assertNameNotDuplicated(String name) {
    // 1) 상품명 검증
    validator.requireNonBlank("name", name);

    // 2) 상품명 GSI 중복 조회 요청 생성
    QueryRequest request =
        QueryRequest.builder()
            .tableName(table)
            .indexName(ProductDdbSchema.INDEX_NAME)
            .keyConditionExpression(ProductDdbExpressions.conditionNameEquals())
            .expressionAttributeNames(namesOf(ProductDdbSchema.FIELD_NAME))
            .expressionAttributeValues(
                Map.of(ProductDdbExpressions.valueName(), ProductItemMapper.stringAttr(name)))
            .projectionExpression(ProductDdbSchema.FIELD_ID)
            .limit(1)
            .build();

    // 3) 중복 상품명이 존재하면 예외 처리
    if (!dynamoDbClient.query(request).items().isEmpty()) {
      throw new ProductCustomException(ProductExceptionCode.DUPLICATE_NAME);
    }
  }

  private static Map<String, String> namesOf(String... fields) {
    Set<String> targets = Set.of(fields);
    Map<String, String> names = new LinkedHashMap<>();
    for (Map.Entry<String, String> entry : ProductDdbExpressions.namesForProductFields().entrySet()) {
      if (targets.contains(entry.getValue())) {
        names.put(entry.getKey(), entry.getValue());
      }
    }
    return names;
  }
}