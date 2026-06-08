package com.memecommerce.product.infra.repository;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.entity.ProductTag;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.constants.ProductDdbExpressions;
import com.memecommerce.product.infra.constants.ProductDdbSchema;
import com.memecommerce.product.infra.mapper.CreateProductMapper;
import com.memecommerce.product.infra.mapper.PatchProductItemMapper;
import com.memecommerce.product.infra.mapper.ProductItemMapper;
import com.memecommerce.product.infra.validator.ProductValidator;
import com.memecommerce.product.port.repository.ProductAtomicRepositoryV1;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductCommand;
import com.memecommerce.product.port.usecase.command.PatchProductTagsCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class ProductAtomicRepositoryImplV1 implements ProductAtomicRepositoryV1 {

  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final ProductValidator validator;

  public ProductAtomicRepositoryImplV1(
      String table,
      DynamoDbClient dynamoDbClient,
      ProductValidator validator
  ) {
    this.table = ProductRepositorySupport.requireTable(table);
    this.dynamoDbClient = ProductRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.validator = Objects.requireNonNull(validator);
  }

  @Override
  public void createDraft(Product product) {
    // 1) 상품 생성 요청 검증
    validator.validateCreate(product);

    // 2) 신규 상품 PutItem 요청 생성
    PutItemRequest request =
        PutItemRequest.builder()
            .tableName(table)
            .item(CreateProductMapper.toItem(product))
            .conditionExpression(ProductDdbExpressions.conditionAttributeNotExistsId())
            .expressionAttributeNames(namesOf(ProductDdbSchema.FIELD_ID))
            .build();

    // 3) id 중복 없이 상품 초안 저장
    dynamoDbClient.putItem(request);
  }

  @Override
  public Product update(UpdateProductCommand command, Instant now) {
    // 1) 상품 수정 요청 검증
    validator.validateUpdate(command, now);

    // 2) 상품 수정 UpdateItem 요청 생성
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(ProductRepositorySupport.pk(command.getId()))
            .updateExpression(PatchProductItemMapper.updateExpression())
            .conditionExpression(PatchProductItemMapper.ownerConditionExpression())
            .expressionAttributeNames(PatchProductItemMapper.updateAttributeNames())
            .expressionAttributeValues(PatchProductItemMapper.updateAttributeValues(command, now))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      // 3) 상품 수정 후 최신 상품 반환
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      // 4) 상품 미존재 또는 소유자 불일치 처리
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
    }
  }

  @Override
  public Product approve(ApproveRejectProductCommand command, Instant now) {
    // 1) 승인 요청 검증
    validator.validateUpdate(command, now);

    // 2) REVIEW_PENDING -> ON_SALE 상태 전이
    return updateReviewPendingStatus(command, now, ProductStatus.ON_SALE);
  }

  @Override
  public Product reject(ApproveRejectProductCommand command, Instant now) {
    // 1) 반려 요청 검증
    validator.validateUpdate(command, now);

    // 2) REVIEW_PENDING -> REJECTED 상태 전이
    return updateReviewPendingStatus(command, now, ProductStatus.REJECTED);
  }

  @Override
  public Product softDelete(SoftDeleteRestoreProductCommand command, Instant now) {
    // 1) 상품 삭제 Command 검증
    validator.validateSoftDelete(command, now);

    // 2) 상품 삭제 UpdateItem 요청 생성
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(ProductRepositorySupport.pk(command.getId()))
            .updateExpression(ProductDdbExpressions.updateSoftDelete())
            .conditionExpression(ProductDdbExpressions.conditionExistsOwnerStatusAndVer())
            .expressionAttributeNames(
                namesOf(
                    ProductDdbSchema.FIELD_ID,
                    ProductDdbSchema.FIELD_USER_SUB,
                    ProductDdbSchema.FIELD_STATUS,
                    ProductDdbSchema.FIELD_PREVIOUS_STATUS,
                    ProductDdbSchema.FIELD_UPDATED_AT,
                    ProductDdbSchema.FIELD_STATUS_CREATED_AT,
                    ProductDdbSchema.FIELD_SEARCHABLE,
                    ProductDdbSchema.FIELD_VER))
            .expressionAttributeValues(softDeleteAttributeValues(command, now))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      // 3) 상품 상태를 DELETED로 변경하고 최신 상품 반환
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      // 4) 소유자/상태/버전 조건 불일치 처리
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_CONDITION_CHECK_FAILED);
    }
  }

  @Override
  public Product restore(SoftDeleteRestoreProductCommand command, Instant now) {
    // 1) 상품 복원 Command 검증
    validator.validateSoftDelete(command, now);

    // 2) 상품 복원 UpdateItem 요청 생성
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(ProductRepositorySupport.pk(command.getId()))
            .updateExpression(ProductDdbExpressions.updateRestore())
            .conditionExpression(restoreConditionExpression())
            .expressionAttributeNames(
                namesOf(
                    ProductDdbSchema.FIELD_ID,
                    ProductDdbSchema.FIELD_USER_SUB,
                    ProductDdbSchema.FIELD_STATUS,
                    ProductDdbSchema.FIELD_PREVIOUS_STATUS,
                    ProductDdbSchema.FIELD_UPDATED_AT,
                    ProductDdbSchema.FIELD_STATUS_CREATED_AT,
                    ProductDdbSchema.FIELD_SEARCHABLE,
                    ProductDdbSchema.FIELD_VER))
            .expressionAttributeValues(restoreAttributeValues(command, now))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      // 3) 상품 상태를 이전 상태로 복원하고 최신 상품 반환
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      // 4) 소유자/상태/이전 상태/버전 조건 불일치 처리
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_CONDITION_CHECK_FAILED);
    }
  }

  @Override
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

  @Override
  public Product patchTags(PatchProductTagsCommand command, Instant now) {
    // 1) 상품 태그 수정 Command 검증
    validator.validatePatchTags(command, now);

    // 2) 상품 태그 수정 UpdateItem 요청 생성
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(ProductRepositorySupport.pk(command.getId()))
            .updateExpression(ProductDdbExpressions.updatePatchTags())
            .conditionExpression(ProductDdbExpressions.conditionAttributeExistsId())
            .expressionAttributeNames(
                namesOf(
                    ProductDdbSchema.FIELD_ID,
                    ProductDdbSchema.FIELD_TAGS,
                    ProductDdbSchema.FIELD_UPDATED_AT,
                    ProductDdbSchema.FIELD_VER))
            .expressionAttributeValues(patchTagsAttributeValues(command, now))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      // 3) 태그 수정 후 최신 상품 반환
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      // 4) 상품 미존재 처리
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public long incrementViewCount(String id) {
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(ProductRepositorySupport.pk(id))
            .updateExpression(ProductDdbExpressions.updateIncrementViewCount())
            .conditionExpression(ProductDdbExpressions.conditionAttributeExistsId())
            .expressionAttributeNames(
                namesOf(
                    ProductDdbSchema.FIELD_ID,
                    ProductDdbSchema.FIELD_VIEW_COUNT))
            .expressionAttributeValues(viewCountAttributeValues())
            .returnValues(ReturnValue.UPDATED_NEW)
            .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      AttributeValue viewCount = response.attributes().get(ProductDdbSchema.FIELD_VIEW_COUNT);
      if (viewCount == null || viewCount.n() == null || viewCount.n().isBlank()) {
        return 0L;
      }
      return Long.parseLong(viewCount.n());
    } catch (ConditionalCheckFailedException e) {
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);
    }
  }

  private Map<String, AttributeValue> viewCountAttributeValues() {
    return Map.of(
        ProductDdbExpressions.valueZero(), ProductItemMapper.numberAttr(0),
        ProductDdbExpressions.valueOne(), ProductItemMapper.numberAttr(1)
    );
  }

  private Map<String, AttributeValue> patchTagsAttributeValues(
      PatchProductTagsCommand command,
      Instant now
  ) {
    return Map.ofEntries(
        Map.entry(ProductDdbExpressions.valueTags(), productTagListAttr(command.getProductTags())),
        Map.entry(ProductDdbExpressions.valueUpdatedAt(), ProductItemMapper.instantEpochMillisAttr(now)),
        Map.entry(ProductDdbExpressions.valueZero(), ProductItemMapper.numberAttr(0)),
        Map.entry(ProductDdbExpressions.valueOne(), ProductItemMapper.numberAttr(1))
    );
  }

  private AttributeValue productTagListAttr(List<ProductTag> tags) {
    List<AttributeValue> values = new ArrayList<>();
    if (tags != null) {
      for (ProductTag tag : tags) {
        if (tag != null) {
          values.add(ProductItemMapper.stringAttr(tag.getCode()));
        }
      }
    }
    return AttributeValue.builder().l(values).build();
  }

  private Product updateReviewPendingStatus(
      ApproveRejectProductCommand command,
      Instant now,
      ProductStatus targetStatus
  ) {
    // 1) 승인/반려 상태 변경 요청 생성
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(ProductRepositorySupport.pk(command.getId()))
            .updateExpression(ProductDdbExpressions.updateSetStatusWithTimestamps())
            .conditionExpression(reviewPendingConditionExpression())
            .expressionAttributeNames(statusAttributeNames())
            .expressionAttributeValues(reviewPendingStatusAttributeValues(targetStatus, now))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      // 2) REVIEW_PENDING 상태 상품을 목표 상태로 변경
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      // 3) 상태 전이 조건 불일치 처리
      throw new ProductCustomException(ProductExceptionCode.NOT_ALLOW_UPDATE_STATUS);
    }
  }

  private String reviewPendingConditionExpression() {
    return ProductDdbExpressions.conditionAttributeExistsId()
        + " AND "
        + tokenOf(ProductDdbSchema.FIELD_STATUS)
        + " = "
        + ProductDdbExpressions.valueExpectedStatus();
  }

  private String restoreConditionExpression() {
    return ProductDdbExpressions.conditionExistsOwnerStatusAndVer()
        + " AND "
        + tokenOf(ProductDdbSchema.FIELD_PREVIOUS_STATUS)
        + " = "
        + ProductDdbExpressions.valuePreviousStatus();
  }

  private Map<String, String> statusAttributeNames() {
    return namesOf(
        ProductDdbSchema.FIELD_ID,
        ProductDdbSchema.FIELD_STATUS,
        ProductDdbSchema.FIELD_UPDATED_AT,
        ProductDdbSchema.FIELD_STATUS_CREATED_AT);
  }

  private Map<String, AttributeValue> reviewPendingStatusAttributeValues(
      ProductStatus targetStatus,
      Instant now
  ) {
    return Map.of(
        ProductDdbExpressions.valueStatus(), ProductItemMapper.stringAttr(targetStatus.getCode()),
        ProductDdbExpressions.valueUpdatedAt(), ProductItemMapper.instantEpochMillisAttr(now),
        ProductDdbExpressions.valueStatusCreatedAt(),
        ProductItemMapper.stringAttr(PatchProductItemMapper.getStatusCreatedAt(targetStatus, now)),
        ProductDdbExpressions.valueExpectedStatus(),
        ProductItemMapper.stringAttr(ProductStatus.REVIEW_PENDING.getCode())
    );
  }

  private Map<String, AttributeValue> statusAttributeValues(ProductStatus targetStatus, Instant now) {
    return Map.of(
        ProductDdbExpressions.valueStatus(), ProductItemMapper.stringAttr(targetStatus.getCode()),
        ProductDdbExpressions.valueUpdatedAt(), ProductItemMapper.instantEpochMillisAttr(now),
        ProductDdbExpressions.valueStatusCreatedAt(),
        ProductItemMapper.stringAttr(PatchProductItemMapper.getStatusCreatedAt(targetStatus, now))
    );
  }

  private Map<String, AttributeValue> softDeleteAttributeValues(
      SoftDeleteRestoreProductCommand command,
      Instant now
  ) {
    return Map.ofEntries(
        Map.entry(ProductDdbExpressions.valueUserSub(), ProductItemMapper.stringAttr(command.getUserSub())),
        Map.entry(
            ProductDdbExpressions.valuePreviousStatus(),
            ProductItemMapper.stringAttr(command.getPreviousStatus().getCode())
        ),
        Map.entry(
            ProductDdbExpressions.valueStatus(),
            ProductItemMapper.stringAttr(command.getTargetStatus().getCode())
        ),
        Map.entry(ProductDdbExpressions.valueUpdatedAt(), ProductItemMapper.instantEpochMillisAttr(now)),
        Map.entry(
            ProductDdbExpressions.valueStatusCreatedAt(),
            ProductItemMapper.stringAttr(command.getStatusCreatedAt())
        ),
        Map.entry(ProductDdbExpressions.valueSearchable(), ProductItemMapper.boolAttr(command.isSearchable())),
        Map.entry(
            ProductDdbExpressions.valueExpectedStatus(),
            ProductItemMapper.stringAttr(command.getExpectedStatus().getCode())
        ),
        Map.entry(ProductDdbExpressions.valueExpectedVer(), ProductItemMapper.numberAttr(command.getExpectedVer())),
        Map.entry(ProductDdbExpressions.valueOne(), ProductItemMapper.numberAttr(1))
    );
  }

  private Map<String, AttributeValue> restoreAttributeValues(
      SoftDeleteRestoreProductCommand command,
      Instant now
  ) {
    return Map.ofEntries(
        Map.entry(ProductDdbExpressions.valueUserSub(), ProductItemMapper.stringAttr(command.getUserSub())),
        Map.entry(
            ProductDdbExpressions.valueStatus(),
            ProductItemMapper.stringAttr(command.getTargetStatus().getCode())
        ),
        Map.entry(
            ProductDdbExpressions.valuePreviousStatus(),
            ProductItemMapper.stringAttr(command.getPreviousStatus().getCode())
        ),
        Map.entry(ProductDdbExpressions.valueUpdatedAt(), ProductItemMapper.instantEpochMillisAttr(now)),
        Map.entry(
            ProductDdbExpressions.valueStatusCreatedAt(),
            ProductItemMapper.stringAttr(command.getStatusCreatedAt())
        ),
        Map.entry(ProductDdbExpressions.valueSearchable(), ProductItemMapper.boolAttr(command.isSearchable())),
        Map.entry(
            ProductDdbExpressions.valueExpectedStatus(),
            ProductItemMapper.stringAttr(command.getExpectedStatus().getCode())
        ),
        Map.entry(ProductDdbExpressions.valueExpectedVer(), ProductItemMapper.numberAttr(command.getExpectedVer())),
        Map.entry(ProductDdbExpressions.valueOne(), ProductItemMapper.numberAttr(1))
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

  private static String tokenOf(String field) {
    for (Map.Entry<String, String> entry : ProductDdbExpressions.namesForProductFields().entrySet()) {
      if (Objects.equals(entry.getValue(), field)) {
        return entry.getKey();
      }
    }
    throw new IllegalArgumentException("Unsupported product field: " + field);
  }
}
