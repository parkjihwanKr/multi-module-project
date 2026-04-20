package com.memecommerce.product.infra.repository;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.constants.ProductDdbConstants;
import com.memecommerce.product.infra.mapper.ProductItemMapper;
import com.memecommerce.product.infra.validator.ProductValidator;
import com.memecommerce.product.port.repository.ProductQueryRepositoryV1;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

public class ProductQueryRepositoryImplV1 implements ProductQueryRepositoryV1 {
  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final ProductValidator validator;

  public ProductQueryRepositoryImplV1(
      String table, DynamoDbClient dynamoDbClient, ProductValidator validator) {
    if (table == null || table.isBlank()) {
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_TABLE);
    }
    if (dynamoDbClient == null) {
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_DDB_CLIENT);
    }
    this.table = table;
    this.dynamoDbClient = dynamoDbClient;
    this.validator = validator;
  }

  @Override
  public Optional<Product> findById(String productId) {
    validator.requireNonBlank("productId", productId);

    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
            GetItemRequest.builder()
                .tableName(table)
                .key(pk(productId))
                .build())
            .item();

    if (item == null || item.isEmpty()) return Optional.empty();

    return Optional.of(ProductItemMapper.toDomain(item));
  }

  @Override
  public void assertNameNotDuplicated(String name) {
    validator.requireNonBlank("name", name);

    QueryRequest request =
        QueryRequest.builder()
            .tableName(table)
            .indexName(ProductDdbConstants.INDEX_NAME)
            .keyConditionExpression(ProductDdbConstants.CONDITION_NAME_EQUALS)
            .expressionAttributeValues(
                Map.of(ProductDdbConstants.VALUE_NAME, ProductItemMapper.stringAttr(name)))
            .projectionExpression(ProductDdbConstants.FIELD_ID)
            .limit(1)
            .build();

    if (!dynamoDbClient.query(request).items().isEmpty())
      throw new ProductCustomException(ProductExceptionCode.DUPLICATE_NAME);

  }

  private Map<String, AttributeValue> pk(String id) {
    return Map.of(ProductDdbConstants.FIELD_ID, ProductItemMapper.stringAttr(id));
  }
}
