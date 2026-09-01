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
import com.memecommerce.product.infra.export.mapper.ProductDraftCreateDdbMapper;
import com.memecommerce.product.infra.export.mapper.ProductSummaryMapper;
import com.memecommerce.product.infra.export.validator.ProductOutboundValidator;
import com.memecommerce.product.port.export.usecase.command.CreateProductDraftCommand;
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
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;

public class ProductSnapshotDdbOutboundAdapterImplV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final String productOutboxTable;
  private final String inventoryTable;
  private final String commerceCatalogOutboxTable;
  private final ProductOutboundValidator validator;

  public ProductSnapshotDdbOutboundAdapterImplV1(
      DynamoDbClient dynamoDbClient, String table, String productOutboxTable, String inventoryTable,
      String commerceCatalogOutboxTable, ProductOutboundValidator validator) {
    this.dynamoDbClient = ProductRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = ProductRepositorySupport.requireTable(table);
    this.productOutboxTable = ProductRepositorySupport.requireTable(productOutboxTable);
    this.inventoryTable = ProductRepositorySupport.requireTable(inventoryTable);
    this.commerceCatalogOutboxTable = ProductRepositorySupport.requireTable(commerceCatalogOutboxTable);
    this.validator = validator;
  }

  public Product createDraft(CreateProductDraftCommand command, Instant now) {
    // 1) export command 필수값 검증
    validateCreateDraft(command, now);

    try {
      // 2) 상품과 파생 테이블, 두 outbox를 하나의 트랜잭션으로 저장
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .put(ProductDraftCreateDdbMapper.productPut(table, command, now)).build(),
                  TransactWriteItem.builder()
                      .put(ProductDraftCreateDdbMapper.inventoryPut(inventoryTable, command, now)).build(),
                  TransactWriteItem.builder()
                      .put(ProductDraftCreateDdbMapper.uniqueNamePut(table, command, now)).build(),
                  TransactWriteItem.builder()
                      .update(ProductDraftCreateDdbMapper.productSummaryUpdate(table, command, now)).build(),
                  TransactWriteItem.builder()
                      .put(ProductDraftCreateDdbMapper.productOutboxPut(productOutboxTable, command, now)).build(),
                  TransactWriteItem.builder()
                      .put(
                          ProductDraftCreateDdbMapper.commerceCatalogOutboxPut(
                              commerceCatalogOutboxTable, command, now))
                      .build())
              .build());
    } catch (software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException e) {
      // 3) at-least-once 재전달은 동일 상품 스냅샷 반환으로 멱등 처리
      return findById(command.getId())
          .orElseThrow(() -> new ProductCustomException(ProductExceptionCode.PRODUCT_CONDITION_CHECK_FAILED));
    } catch (DynamoDbException e) {
      throw new ProductCustomException(ProductExceptionCode.DDB_ERROR);
    }

    // 4) 저장된 상품을 스냅샷으로 반환
    return findById(command.getId())
        .orElseThrow(() -> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
  }

  private void validateCreateDraft(CreateProductDraftCommand command, Instant now) {
    validator.requireNonNull("command", command);
    validator.requireNonNull("now", now);
    validator.requireNonBlank("id", command.getId());
    validator.requireNonBlank("userSub", command.getUserSub());
    validator.requireNonBlank("ownerNickname", command.getOwnerNickname());
    validator.requireNonBlank("name", command.getName());
    validator.requireNonNull("quantity", command.getQuantity());
    validator.requireNonNull("price", command.getPrice());
    validator.requireNonNull("saleStartAt", command.getSaleStartAt());
    validator.requireNonNull("saleEndAt", command.getSaleEndAt());
    validator.requireNonBlank("productOutboxId", command.getProductOutboxId());
    validator.requireNonBlank("productEventType", command.getProductEventType());
    validator.requireNonBlank("commerceCatalogOutboxId", command.getCommerceCatalogOutboxId());
    validator.requireNonBlank("commerceCatalogEventType", command.getCommerceCatalogEventType());
    validator.requireNonBlank("commerceCatalogPayloadJson", command.getCommerceCatalogPayloadJson());
    if (command.getQuantity() < 0L || command.getPrice().signum() < 0
        || !command.getSaleEndAt().isAfter(command.getSaleStartAt())) {
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS);
    }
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
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      // SQS at-least-once 전달로 이미 목표 상태가 된 경우에는 멱등 성공으로 처리한다.
      if (isAlreadyAtStatus(e.item(), nextStatus)) {
        return ProductItemMapper.toDomain(e.item());
      }
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_CONDITION_CHECK_FAILED);
    } catch (DynamoDbException e) {
      throw new ProductCustomException(ProductExceptionCode.DDB_ERROR);
    }
  }

  private static boolean isAlreadyAtStatus(
      Map<String, AttributeValue> item, ProductStatus expectedStatus) {
    if (item == null || item.isEmpty()) {
      return false;
    }
    AttributeValue status = item.get(ProductDdbSchema.FIELD_STATUS);
    return status != null && expectedStatus.getCode().equals(status.s());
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
