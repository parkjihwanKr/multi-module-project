package com.memecommerce.product.infra.export.repository;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.entity.ProductSummary;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.ddb.mapper.ProductItemMapper;
import com.memecommerce.product.infra.ddb.schema.ProductDdbSchema;
import com.memecommerce.product.infra.ddb.support.ProductRepositorySupport;
import com.memecommerce.product.infra.export.constants.ProductDdbExpressions;
import com.memecommerce.product.infra.export.mapper.PatchProductItemMapper;
import com.memecommerce.product.infra.export.mapper.ProductSummaryMapper;
import com.memecommerce.product.infra.export.validator.ProductOutboundValidator;
import com.memecommerce.product.port.export.usecase.command.PatchProductStatusCommand;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class ProductSnapshotDdbOutboundAdapterImplV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final ProductOutboundValidator validator;

  public ProductSnapshotDdbOutboundAdapterImplV1(
      DynamoDbClient dynamoDbClient, String table, ProductOutboundValidator validator) {
    this.dynamoDbClient = ProductRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = ProductRepositorySupport.requireTable(table);
    this.validator = validator;
  }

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
    if (item == null || item.isEmpty()) return Optional.empty();

    // 4) DynamoDB item을 Product 도메인으로 변환
    return Optional.of(ProductItemMapper.toDomain(item));
  }

  public int getMyProductTotalCount(String sub) {
    return findSummaryBySub(sub)
        .map(summary -> Math.max(summary.getTotalCount(), 0))
        .orElse(0);
  }

  private Optional<ProductSummary> findSummaryBySub(String sub){
    validator.validateSub(sub);

    GetItemResponse response;
    try {
      response = dynamoDbClient.getItem(
          GetItemRequest.builder()
              .tableName(table)
              .key(ProductRepositorySupport.pk(ProductSummary.idOf(sub)))
              .build());
    } catch (DynamoDbException ddbException) {
      throw new ProductCustomException(ProductExceptionCode.DDB_ERROR);
    }

    if (response.item() == null || response.item().isEmpty()) return Optional.empty();

    return Optional.ofNullable(ProductSummaryMapper.toDomain(response.item()));
  }

  public Product updateSoldOut(String id, Instant now) {
    // 1) 품절 변경 UpdateItem 요청 생성
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(ProductRepositorySupport.pk(id))
            .updateExpression(ProductDdbExpressions.updateSetStatusWithTimestamps())
            .conditionExpression(ProductDdbExpressions.conditionAttributeExistsId())
            .expressionAttributeNames(statusAttributeNames())
            .expressionAttributeValues(statusAttributeValues(ProductStatus.SOLD_OUT, now))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      // 2) 품절 변경 후 최신 상품 반환
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      // 3) 상품 미존재 처리
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);
    }
  }

  public Product patchOnSaleStatus(PatchProductStatusCommand command, Instant now) {
    return patchStatus(command, now);
  }

  public Product patchSaleEndedStatus(PatchProductStatusCommand command, Instant now) {
    return patchStatus(command, now);
  }

  private Product patchStatus(PatchProductStatusCommand command, Instant now) {
    validator.requireNonBlank("id", command.getId());
    validator.requireNonBlank("previousStatus", command.getPreviousStatus());
    validator.requireNonBlank("nextStatus", command.getNextStatus());
    validator.requireNonNull("now", now);

    ProductStatus previousStatus = ProductStatus.from(command.getPreviousStatus());
    ProductStatus nextStatus = ProductStatus.from(command.getNextStatus());
    if (!previousStatus.canTransitTo(nextStatus)) {
      throw new ProductCustomException(ProductExceptionCode.NOT_ALLOW_UPDATE_STATUS);
    }

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(ProductRepositorySupport.pk(command.getId()))
        .conditionExpression(ProductDdbExpressions.conditionAttributeExistsId()
            + " AND " + ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_STATUS)
            + " = " + ProductDdbExpressions.valueExpectedStatus())
        .updateExpression(ProductDdbExpressions.updateSetStatusWithTimestamps()
            + " ADD " + ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_VER)
            + " " + ProductDdbExpressions.valueOne())
        .expressionAttributeNames(onSaleStatusAttributeNames())
        .expressionAttributeValues(onSaleStatusAttributeValues(previousStatus, nextStatus, now))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_CONDITION_CHECK_FAILED);
    } catch (DynamoDbException e) {
      throw new ProductCustomException(ProductExceptionCode.DDB_ERROR);
    }
  }

  private Map<String, String> onSaleStatusAttributeNames() {
    return namesOf(
        ProductDdbSchema.FIELD_ID,
        ProductDdbSchema.FIELD_STATUS,
        ProductDdbSchema.FIELD_UPDATED_AT,
        ProductDdbSchema.FIELD_STATUS_CREATED_AT,
        ProductDdbSchema.FIELD_VER);
  }

  private Map<String, AttributeValue> onSaleStatusAttributeValues(
      ProductStatus previousStatus, ProductStatus nextStatus, Instant now) {
    Map<String, AttributeValue> values = new java.util.HashMap<>(statusAttributeValues(nextStatus, now));
    values.put(
        ProductDdbExpressions.valueExpectedStatus(),
        ProductItemMapper.stringAttr(previousStatus.getCode()));
    values.put(ProductDdbExpressions.valueOne(), AttributeValue.fromN("1"));
    return values;
  }

  private Map<String, String> statusAttributeNames() {
    return namesOf(
        ProductDdbSchema.FIELD_ID,
        ProductDdbSchema.FIELD_STATUS,
        ProductDdbSchema.FIELD_UPDATED_AT,
        ProductDdbSchema.FIELD_STATUS_CREATED_AT);
  }

  private Map<String, AttributeValue> statusAttributeValues(ProductStatus targetStatus, Instant now) {
    return Map.of(
        ProductDdbExpressions.valueStatus(), ProductItemMapper.stringAttr(targetStatus.getCode()),
        ProductDdbExpressions.valueUpdatedAt(), ProductItemMapper.instantEpochMillisAttr(now),
        ProductDdbExpressions.valueStatusCreatedAt(),
        ProductItemMapper.stringAttr(PatchProductItemMapper.getStatusCreatedAt(targetStatus, now))
    );
  }

  private static Map<String, String> namesOf(String... fields) {
    Set<String> targets = Set.of(fields);
    Map<String, String> names = new java.util.LinkedHashMap<>();
    for (Map.Entry<String, String> entry : ProductDdbExpressions.namesForProductFields().entrySet()) {
      if (targets.contains(entry.getValue())) {
        names.put(entry.getKey(), entry.getValue());
      }
    }
    return names;
  }
}
