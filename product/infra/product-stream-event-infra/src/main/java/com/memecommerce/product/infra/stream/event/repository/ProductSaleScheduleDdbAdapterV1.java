package com.memecommerce.product.infra.stream.event.repository;

import com.memecommerce.product.port.stream.event.usecase.result.ProductSaleScheduleWindow;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;

public final class ProductSaleScheduleDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String productsTable;

  public ProductSaleScheduleDdbAdapterV1(DynamoDbClient dynamoDbClient, String productsTable) {
    this.dynamoDbClient = Objects.requireNonNull(dynamoDbClient);
    this.productsTable = requireNonBlank("productsTable", productsTable);
  }

  public Optional<ProductSaleScheduleWindow> getSaleWindow(String productId) {
    Map<String, AttributeValue> item = dynamoDbClient.getItem(GetItemRequest.builder()
        .tableName(productsTable)
        .key(Map.of("id", AttributeValue.fromS(productId)))
        .consistentRead(true)
        .build()).item();
    if (item == null || item.isEmpty()) return Optional.empty();

    Instant saleStartAt = instantValue(item, "saleStartAt");
    Instant saleEndAt = instantValue(item, "saleEndAt");
    if (saleStartAt == null || saleEndAt == null || !saleEndAt.isAfter(saleStartAt)) {
      return Optional.empty();
    }
    return Optional.of(ProductSaleScheduleWindow.of(productId, saleStartAt, saleEndAt));
  }

  private static Instant instantValue(Map<String, AttributeValue> item, String field) {
    AttributeValue value = item.get(field);
    if (value == null || value.n() == null) return null;
    return Instant.ofEpochMilli(Long.parseLong(value.n()));
  }

  private static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value.trim();
  }
}
