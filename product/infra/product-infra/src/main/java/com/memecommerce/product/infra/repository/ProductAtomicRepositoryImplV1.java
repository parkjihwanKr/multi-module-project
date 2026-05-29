package com.memecommerce.product.infra.repository;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.constants.ProductDdbConstants;
import com.memecommerce.product.infra.mapper.CreateProductMapper;
import com.memecommerce.product.infra.mapper.PatchProductItemMapper;
import com.memecommerce.product.infra.mapper.ProductItemMapper;
import com.memecommerce.product.infra.validator.ProductValidator;
import com.memecommerce.product.port.repository.ProductAtomicRepositoryV1;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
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
            .conditionExpression(ProductDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
            .expressionAttributeNames(
                Map.of(ProductDdbConstants.NAME_PK, ProductDdbConstants.FIELD_ID)
            )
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
            .updateExpression(ProductDdbConstants.UPDATE_SET_UPDATE_FIELDS)
            .conditionExpression(ProductDdbConstants.CONDITION_EXISTS_ID_AND_MATCH_USER_SUB)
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
            .updateExpression(ProductDdbConstants.UPDATE_SOFT_DELETE)
            .conditionExpression(ProductDdbConstants.CONDITION_EXISTS_OWNER_STATUS_AND_VER)
            .expressionAttributeNames(softDeleteRestoreAttributeNames())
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
            .updateExpression(ProductDdbConstants.UPDATE_RESTORE)
            .conditionExpression(restoreConditionExpression())
            .expressionAttributeNames(softDeleteRestoreAttributeNames())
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
            .updateExpression(ProductDdbConstants.UPDATE_SET_UPDATE_FIELDS)
            .conditionExpression(ProductDdbConstants.CONDITION_EXISTS_ID_AND_MATCH_USER_SUB)
            .expressionAttributeNames(PatchProductItemMapper.updateAttributeNames())
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      // 2) 품절 변경 후 최신 상품 반환
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      // 3) 상품 미존재 또는 소유자 불일치 처리
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
    }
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
            .updateExpression(ProductDdbConstants.UPDATE_SET_STATUS_WITH_TIMESTAMPS)
            .conditionExpression(
                ProductDdbConstants.CONDITION_ATTRIBUTE_EXISTS_ID
                    + " AND "
                    + ProductDdbConstants.NAME_STATUS
                    + " = "
                    + ProductDdbConstants.VALUE_EXPECTED_STATUS
            )
            .expressionAttributeNames(
                Map.of(
                    ProductDdbConstants.NAME_ID,
                    ProductDdbConstants.FIELD_ID,
                    ProductDdbConstants.NAME_STATUS,
                    ProductDdbConstants.FIELD_STATUS,
                    ProductDdbConstants.NAME_UPDATED_AT,
                    ProductDdbConstants.FIELD_UPDATED_AT,
                    ProductDdbConstants.NAME_STATUS_CREATED_AT,
                    ProductDdbConstants.FIELD_STATUS_CREATED_AT
                )
            )
            .expressionAttributeValues(
                Map.of(
                    ProductDdbConstants.VALUE_STATUS,
                    ProductItemMapper.stringAttr(targetStatus.getCode()),
                    ProductDdbConstants.VALUE_UPDATED_AT,
                    ProductItemMapper.instantEpochMillisAttr(now),
                    ProductDdbConstants.VALUE_STATUS_CREATED_AT,
                    ProductItemMapper.stringAttr(
                        PatchProductItemMapper.getStatusCreatedAt(targetStatus, now)
                    ),
                    ProductDdbConstants.VALUE_EXPECTED_STATUS,
                    ProductItemMapper.stringAttr(ProductStatus.REVIEW_PENDING.getCode())
                )
            )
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

  private String restoreConditionExpression() {
    return ProductDdbConstants.CONDITION_EXISTS_OWNER_STATUS_AND_VER
        + " AND "
        + ProductDdbConstants.NAME_PREVIOUS_STATUS
        + " = "
        + ProductDdbConstants.VALUE_PREVIOUS_STATUS;
  }

  private Map<String, String> softDeleteRestoreAttributeNames() {
    return Map.ofEntries(
        Map.entry(ProductDdbConstants.NAME_ID, ProductDdbConstants.FIELD_ID),
        Map.entry(ProductDdbConstants.NAME_USER_SUB, ProductDdbConstants.FIELD_USER_SUB),
        Map.entry(ProductDdbConstants.NAME_STATUS, ProductDdbConstants.FIELD_STATUS),
        Map.entry(ProductDdbConstants.NAME_PREVIOUS_STATUS, ProductDdbConstants.FIELD_PREVIOUS_STATUS),
        Map.entry(ProductDdbConstants.NAME_UPDATED_AT, ProductDdbConstants.FIELD_UPDATED_AT),
        Map.entry(ProductDdbConstants.NAME_STATUS_CREATED_AT, ProductDdbConstants.FIELD_STATUS_CREATED_AT),
        Map.entry(ProductDdbConstants.NAME_SEARCHABLE, ProductDdbConstants.FIELD_SEARCHABLE),
        Map.entry(ProductDdbConstants.NAME_VER, ProductDdbConstants.FIELD_VER)
    );
  }

  private Map<String, AttributeValue> softDeleteAttributeValues(
      SoftDeleteRestoreProductCommand command,
      Instant now
  ) {
    return Map.ofEntries(
        Map.entry(
            ProductDdbConstants.VALUE_USER_SUB,
            ProductItemMapper.stringAttr(command.getUserSub())
        ),
        Map.entry(
            ProductDdbConstants.VALUE_PREVIOUS_STATUS,
            ProductItemMapper.stringAttr(command.getPreviousStatus().getCode())
        ),
        Map.entry(
            ProductDdbConstants.VALUE_STATUS,
            ProductItemMapper.stringAttr(command.getTargetStatus().getCode())
        ),
        Map.entry(
            ProductDdbConstants.VALUE_UPDATED_AT,
            ProductItemMapper.instantEpochMillisAttr(now)
        ),
        Map.entry(
            ProductDdbConstants.VALUE_STATUS_CREATED_AT,
            ProductItemMapper.stringAttr(command.getStatusCreatedAt())
        ),
        Map.entry(
            ProductDdbConstants.VALUE_SEARCHABLE,
            ProductItemMapper.boolAttr(command.isSearchable())
        ),
        Map.entry(
            ProductDdbConstants.VALUE_EXPECTED_STATUS,
            ProductItemMapper.stringAttr(command.getExpectedStatus().getCode())
        ),
        Map.entry(
            ProductDdbConstants.VALUE_EXPECTED_VER,
            ProductItemMapper.numberAttr(command.getExpectedVer())
        ),
        Map.entry(
            ProductDdbConstants.VALUE_ONE,
            ProductItemMapper.numberAttr(1)
        )
    );
  }

  private Map<String, AttributeValue> restoreAttributeValues(
      SoftDeleteRestoreProductCommand command,
      Instant now
  ) {
    return Map.ofEntries(
        Map.entry(
            ProductDdbConstants.VALUE_USER_SUB,
            ProductItemMapper.stringAttr(command.getUserSub())
        ),
        Map.entry(
            ProductDdbConstants.VALUE_STATUS,
            ProductItemMapper.stringAttr(command.getTargetStatus().getCode())
        ),
        Map.entry(
            ProductDdbConstants.VALUE_PREVIOUS_STATUS,
            ProductItemMapper.stringAttr(command.getTargetStatus().getCode())
        ),
        Map.entry(
            ProductDdbConstants.VALUE_UPDATED_AT,
            ProductItemMapper.instantEpochMillisAttr(now)
        ),
        Map.entry(
            ProductDdbConstants.VALUE_STATUS_CREATED_AT,
            ProductItemMapper.stringAttr(command.getStatusCreatedAt())
        ),
        Map.entry(
            ProductDdbConstants.VALUE_SEARCHABLE,
            ProductItemMapper.boolAttr(command.isSearchable())
        ),
        Map.entry(
            ProductDdbConstants.VALUE_EXPECTED_STATUS,
            ProductItemMapper.stringAttr(command.getExpectedStatus().getCode())
        ),
        Map.entry(
            ProductDdbConstants.VALUE_EXPECTED_VER,
            ProductItemMapper.numberAttr(command.getExpectedVer())
        ),
        Map.entry(
            ProductDdbConstants.VALUE_ONE,
            ProductItemMapper.numberAttr(1)
        )
    );
  }
}