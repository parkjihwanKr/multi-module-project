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
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class ProductAtomicRepositoryImplV1 implements ProductAtomicRepositoryV1 {
  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final ProductValidator validator;

  public ProductAtomicRepositoryImplV1(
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
  public void createDraft(Product product) {
    validator.validateCreate(product);

    PutItemRequest request =
        PutItemRequest.builder()
            .tableName(table)
            .item(CreateProductMapper.toItem(product))
            .conditionExpression(ProductDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
            .expressionAttributeNames(
                Map.of(ProductDdbConstants.NAME_PK, ProductDdbConstants.FIELD_ID))
            .build();

    dynamoDbClient.putItem(request);
  }

  @Override
  public Product update(UpdateProductCommand command, Instant now) {
    validator.validateUpdate(command, now);

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(pk(command.getId()))
            .updateExpression(ProductDdbConstants.UPDATE_SET_UPDATE_FIELDS)
            .conditionExpression(ProductDdbConstants.CONDITION_EXISTS_ID_AND_MATCH_USER_SUB)
            .expressionAttributeNames(PatchProductItemMapper.updateAttributeNames())
            .expressionAttributeValues(PatchProductItemMapper.updateAttributeValues(command, now))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
    }
  }

  @Override
  public Product approve(ApproveRejectProductCommand command, Instant now) {
    validator.validateUpdate(command, now);
    return updateReviewPendingStatus(command, now, ProductStatus.ON_SALE);
  }

  @Override
  public Product reject(ApproveRejectProductCommand command, Instant now) {
    validator.validateUpdate(command, now);
    return updateReviewPendingStatus(command, now, ProductStatus.REJECTED);
  }

  @Override
  public Product softDelete(ApproveRejectProductCommand command, Instant now) {
    validator.validateUpdate(command, now);

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(pk(command.getId()))
            .updateExpression(
                "SET "
                    + ProductDdbConstants.NAME_PREVIOUS_STATUS
                    + " = "
                    + ProductDdbConstants.NAME_STATUS
                    + ", "
                    + ProductDdbConstants.NAME_STATUS
                    + " = "
                    + ProductDdbConstants.VALUE_STATUS
                    + ", "
                    + ProductDdbConstants.NAME_UPDATED_AT
                    + " = "
                    + ProductDdbConstants.VALUE_UPDATED_AT
                    + ", "
                    + ProductDdbConstants.NAME_STATUS_CREATED_AT
                    + " = "
                    + ProductDdbConstants.VALUE_STATUS_CREATED_AT)
            .conditionExpression(
                ProductDdbConstants.CONDITION_EXISTS_ID_AND_MATCH_USER_SUB
                    + " AND "
                    + ProductDdbConstants.NAME_STATUS
                    + " <> "
                    + ProductDdbConstants.VALUE_STATUS)
            .expressionAttributeNames(
                Map.of(
                    ProductDdbConstants.NAME_ID, ProductDdbConstants.FIELD_ID,
                    ProductDdbConstants.NAME_USER_SUB, ProductDdbConstants.FIELD_USER_SUB,
                    ProductDdbConstants.NAME_STATUS, ProductDdbConstants.FIELD_STATUS,
                    ProductDdbConstants.NAME_PREVIOUS_STATUS, ProductDdbConstants.FIELD_PREVIOUS_STATUS,
                    ProductDdbConstants.NAME_UPDATED_AT, ProductDdbConstants.FIELD_UPDATED_AT,
                    ProductDdbConstants.NAME_STATUS_CREATED_AT, ProductDdbConstants.FIELD_STATUS_CREATED_AT))
            .expressionAttributeValues(
                Map.of(
                    ProductDdbConstants.VALUE_USER_SUB,
                    ProductItemMapper.stringAttr(command.getSub()),
                    ProductDdbConstants.VALUE_STATUS,
                    ProductItemMapper.stringAttr(ProductStatus.DELETED.getCode()),
                    ProductDdbConstants.VALUE_UPDATED_AT,
                    ProductItemMapper.instantEpochMillisAttr(now),
                    ProductDdbConstants.VALUE_STATUS_CREATED_AT,
                    ProductItemMapper.stringAttr(
                        PatchProductItemMapper.getStatusCreatedAt(ProductStatus.DELETED, now))))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
    }
  }

  @Override
  public Product restore(ApproveRejectProductCommand command, Instant now) {
    validator.validateUpdate(command, now);

    Product deleted = findOwnedProduct(command);
    ProductStatus targetStatus = deleted.getPreviousStatus();

    if (deleted.getStatus() != ProductStatus.DELETED || targetStatus == null) {
      throw new ProductCustomException(ProductExceptionCode.NOT_ALLOW_UPDATE_STATUS);
    }

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(pk(command.getId()))
            .updateExpression(
                "SET "
                    + ProductDdbConstants.NAME_STATUS
                    + " = "
                    + ProductDdbConstants.VALUE_STATUS
                    + ", "
                    + ProductDdbConstants.NAME_UPDATED_AT
                    + " = "
                    + ProductDdbConstants.VALUE_UPDATED_AT
                    + ", "
                    + ProductDdbConstants.NAME_STATUS_CREATED_AT
                    + " = "
                    + ProductDdbConstants.VALUE_STATUS_CREATED_AT
                    + " REMOVE "
                    + ProductDdbConstants.NAME_PREVIOUS_STATUS)
            .conditionExpression(
                ProductDdbConstants.CONDITION_EXISTS_ID_AND_MATCH_USER_SUB
                    + " AND "
                    + ProductDdbConstants.NAME_STATUS
                    + " = "
                    + ProductDdbConstants.VALUE_EXPECTED_STATUS
                    + " AND "
                    + ProductDdbConstants.NAME_PREVIOUS_STATUS
                    + " = "
                    + ProductDdbConstants.VALUE_PREVIOUS_STATUS)
            .expressionAttributeNames(
                Map.of(
                    ProductDdbConstants.NAME_ID, ProductDdbConstants.FIELD_ID,
                    ProductDdbConstants.NAME_USER_SUB, ProductDdbConstants.FIELD_USER_SUB,
                    ProductDdbConstants.NAME_STATUS, ProductDdbConstants.FIELD_STATUS,
                    ProductDdbConstants.NAME_PREVIOUS_STATUS, ProductDdbConstants.FIELD_PREVIOUS_STATUS,
                    ProductDdbConstants.NAME_UPDATED_AT, ProductDdbConstants.FIELD_UPDATED_AT,
                    ProductDdbConstants.NAME_STATUS_CREATED_AT, ProductDdbConstants.FIELD_STATUS_CREATED_AT))
            .expressionAttributeValues(
                Map.of(
                    ProductDdbConstants.VALUE_USER_SUB,
                    ProductItemMapper.stringAttr(command.getSub()),
                    ProductDdbConstants.VALUE_STATUS,
                    ProductItemMapper.stringAttr(targetStatus.getCode()),
                    ProductDdbConstants.VALUE_UPDATED_AT,
                    ProductItemMapper.instantEpochMillisAttr(now),
                    ProductDdbConstants.VALUE_STATUS_CREATED_AT,
                    ProductItemMapper.stringAttr(
                        PatchProductItemMapper.getStatusCreatedAt(targetStatus, now)),
                    ProductDdbConstants.VALUE_EXPECTED_STATUS,
                    ProductItemMapper.stringAttr(ProductStatus.DELETED.getCode()),
                    ProductDdbConstants.VALUE_PREVIOUS_STATUS,
                    ProductItemMapper.stringAttr(targetStatus.getCode())))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new ProductCustomException(ProductExceptionCode.NOT_ALLOW_UPDATE_STATUS);
    }
  }

  @Override
  public Product updateSoldOut(String id, Instant now) {
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(pk(id))
            .updateExpression(ProductDdbConstants.UPDATE_SET_UPDATE_FIELDS)
            .conditionExpression(ProductDdbConstants.CONDITION_EXISTS_ID_AND_MATCH_USER_SUB)
            .expressionAttributeNames(PatchProductItemMapper.updateAttributeNames())
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
    }
  }

  private Product updateReviewPendingStatus(
      ApproveRejectProductCommand command, Instant now, ProductStatus targetStatus) {
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(pk(command.getId()))
            .updateExpression(ProductDdbConstants.UPDATE_SET_STATUS_WITH_TIMESTAMPS)
            .conditionExpression(
                ProductDdbConstants.CONDITION_ATTRIBUTE_EXISTS_ID
                    + " AND "
                    + ProductDdbConstants.NAME_STATUS
                    + " = "
                    + ProductDdbConstants.VALUE_EXPECTED_STATUS)
            .expressionAttributeNames(
                Map.of(
                    ProductDdbConstants.NAME_STATUS, ProductDdbConstants.FIELD_STATUS,
                    ProductDdbConstants.NAME_UPDATED_AT, ProductDdbConstants.FIELD_UPDATED_AT,
                    ProductDdbConstants.NAME_STATUS_CREATED_AT, ProductDdbConstants.FIELD_STATUS_CREATED_AT))
            .expressionAttributeValues(
                Map.of(
                    ProductDdbConstants.VALUE_STATUS,
                    ProductItemMapper.stringAttr(targetStatus.getCode()),
                    ProductDdbConstants.VALUE_UPDATED_AT,
                    ProductItemMapper.instantEpochMillisAttr(now),
                    ProductDdbConstants.VALUE_STATUS_CREATED_AT,
                    ProductItemMapper.stringAttr(PatchProductItemMapper.getStatusCreatedAt(targetStatus, now)),
                    ProductDdbConstants.VALUE_EXPECTED_STATUS,
                    ProductItemMapper.stringAttr(ProductStatus.REVIEW_PENDING.getCode())))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new ProductCustomException(ProductExceptionCode.NOT_ALLOW_UPDATE_STATUS);
    }
  }

  private Product findOwnedProduct(ApproveRejectProductCommand command) {
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(pk(command.getId()))
                    .build())
            .item();

    if (item == null || item.isEmpty()) {
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);
    }

    Product product = ProductItemMapper.toDomain(item);
    if (!command.getSub().equals(product.getUserSub())) {
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
    }
    return product;
  }

  private Map<String, AttributeValue> pk(String id) {
    return Map.of(ProductDdbConstants.FIELD_ID, ProductItemMapper.stringAttr(id));
  }
}
