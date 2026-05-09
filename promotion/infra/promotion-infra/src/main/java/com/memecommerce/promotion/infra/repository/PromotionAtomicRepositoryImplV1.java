package com.memecommerce.promotion.infra.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.constants.PromotionDdbConstants;
import com.memecommerce.promotion.infra.mapper.PatchPromotionItemMapper;
import com.memecommerce.promotion.infra.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.validator.PromotionValidator;
import com.memecommerce.promotion.port.repository.PromotionAtomicRepositoryV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.SoftDeleteOrRestorePromotionCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class PromotionAtomicRepositoryImplV1 implements PromotionAtomicRepositoryV1 {
  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final PromotionValidator validator;

  public PromotionAtomicRepositoryImplV1(
      String table, DynamoDbClient dynamoDbClient, PromotionValidator validator) {
    if (table == null || table.isBlank())
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_TABLE);
    if (dynamoDbClient == null)
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_DDB_CLIENT);
    if (validator == null)
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_FIELDS, "validator");
    this.table = table;
    this.dynamoDbClient = dynamoDbClient;
    this.validator = validator;
  }

  @Override
  public void create(Promotion promotion) {
    validator.validateCreate(promotion);

    PutItemRequest request =
        PutItemRequest.builder()
            .tableName(table)
            .item(PromotionItemMapper.toItem(promotion))
            .conditionExpression(PromotionDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
            .expressionAttributeNames(
                Map.of(PromotionDdbConstants.NAME_ID, PromotionDdbConstants.FIELD_ID))
            .build();

    try {
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException e) {
      throw new PromotionCustomException(PromotionExceptionCode.ALREADY_EXISTS);
    }
  }

  @Override
  public Promotion patch(PatchPromotionCommand command, Instant now) {
    validator.validatePatch(command, now);

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(Map.of(
                PromotionDdbConstants.FIELD_ID, PromotionItemMapper.stringAttr(command.getId())))
            .updateExpression(PatchPromotionItemMapper.updateExpression(command))
            .conditionExpression(conditionExpression(command))
            .expressionAttributeNames(PatchPromotionItemMapper.updateAttributeNames(command))
            .expressionAttributeValues(PatchPromotionItemMapper.updateAttributeValues(command, now))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return PromotionItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new PromotionCustomException(PromotionExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public void restore(SoftDeleteOrRestorePromotionCommand command, Instant now){
    validator.validateRestore(command, now);

    UpdateItemRequest request = null;
//        UpdateItemRequest.builder()
//            .tableName(table)
//            .key(Map.of(
//                PromotionDdbConstants.FIELD_ID, PromotionItemMapper.stringAttr(command.getId())))
//            .updateExpression(PatchPromotionItemMapper.softDeleteOrRestoreExpression(command))
//            .conditionExpression(conditionExpression(command))
//            .expressionAttributeNames(PatchPromotionItemMapper.updateAttributeNames(command))
//            .expressionAttributeValues(PatchPromotionItemMapper.updateAttributeValues(command, now))
//            .returnValues(ReturnValue.ALL_NEW)
//            .build();

    try {
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException e) {
      throw new PromotionCustomException(PromotionExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public void softDelete(SoftDeleteOrRestorePromotionCommand command, Instant now) {
    validator.validateSoftDelete(command, now);

    UpdateItemRequest request = null;
//        UpdateItemRequest.builder()
//            .tableName(table)
//            .key(Map.of(
//                PromotionDdbConstants.FIELD_ID, PromotionItemMapper.stringAttr(command.getId())))
//            .updateExpression(PatchPromotionItemMapper.softDeleteOrRestoreExpression(command))
//            .conditionExpression(conditionExpression(command))
//            .expressionAttributeNames(PatchPromotionItemMapper.updateAttributeNames(command))
//            .expressionAttributeValues(PatchPromotionItemMapper.updateAttributeValues(command, now))
//            .returnValues(ReturnValue.ALL_NEW)
//            .build();

    try {
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException e) {
      throw new PromotionCustomException(PromotionExceptionCode.NOT_FOUND);
    }
  }

  private String conditionExpression(PatchPromotionCommand command) {
    if (command.getExpectedStatus() != null) {
      return PromotionDdbConstants.CONDITION_EXISTS_ID_AND_MATCH_USER_SUB_AND_STATUS;
    }
    return PromotionDdbConstants.CONDITION_EXISTS_ID_AND_MATCH_USER_SUB;
  }
}
