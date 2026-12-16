package com.memecommerce.meme.infra.repository;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.entity.MemeStatus;
import com.memecommerce.meme.domain.exception.MemeCustomException;
import com.memecommerce.meme.domain.exception.MemeExceptionCode;
import com.memecommerce.meme.infra.constants.MemeDdbConstants;
import com.memecommerce.meme.infra.mapper.CreateMemeItemMapper;
import com.memecommerce.meme.infra.mapper.MemeRecordMapper;
import com.memecommerce.meme.infra.validator.MemeValidator;
import com.memecommerce.meme.port.repository.MemeAtomicRepositoryV1;
import com.memecommerce.meme.port.usecase.command.DeleteMemeCommand;
import com.memecommerce.meme.port.usecase.command.PatchMemeCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class MemeAtomicRepositoryImplV1 implements MemeAtomicRepositoryV1 {

  private final String memeTable;
  private final DynamoDbClient dynamoDbClient;
  private final MemeValidator validator;

  public MemeAtomicRepositoryImplV1(
      String memeTable,
      DynamoDbClient dynamoDbClient,
      MemeValidator validator) {

    if (memeTable == null || memeTable.isEmpty()) {
      throw new MemeCustomException(MemeExceptionCode.REQUIRED_TABLE);
    }

    if (dynamoDbClient == null) {
      throw new MemeCustomException(MemeExceptionCode.REQUIRED_FIELDS, "dynamoDbClient");
    }

    if (validator == null) {
      throw new MemeCustomException(MemeExceptionCode.REQUIRED_FIELDS, "validator");
    }

    this.memeTable = memeTable;
    this.dynamoDbClient = dynamoDbClient;
    this.validator = validator;
  }

  @Override
  public void create(Meme meme) {
    // 1) 생성 요청 검증
    validator.validateCreate(meme);

    // 2) 밈 생성 요청
    PutItemRequest req =
        PutItemRequest.builder()
            .tableName(memeTable)
            .item(CreateMemeItemMapper.toItem(meme))
            .conditionExpression(MemeDdbConstants.EXPR_CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
            .expressionAttributeNames(
                Map.of(
                    MemeDdbConstants.EXPR_NAME_PK, MemeDdbConstants.ATTR_ID))
            .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
            .build();

    // 3) DDB put
    dynamoDbClient.putItem(req);
  }

  @Override
  public Meme patch(PatchMemeCommand command, Instant now) {
    // 1) 수정 요청 검증
    if (command == null) {
      throw new MemeCustomException(MemeExceptionCode.REQUIRED_FIELDS, "command");
    }

    validator.validatePatch(command.getId(), command.getName(), command.getDescription(), now);

    // 2) 밈 수정 요청
    UpdateItemRequest req =
        UpdateItemRequest.builder()
            .tableName(memeTable)
            .key(Map.of(MemeDdbConstants.ATTR_ID, getAttributeId(command.getId())))
            .updateExpression(MemeDdbConstants.EXPR_UPDATE_PATCH_MEME)
            .conditionExpression(MemeDdbConstants.EXPR_CONDITION_EXISTS_ID_AND_VER)
            .expressionAttributeNames(
                Map.of(
                    MemeDdbConstants.EXPR_NAME_PK, MemeDdbConstants.ATTR_ID,
                    MemeDdbConstants.EXPR_NAME_VER, MemeDdbConstants.ATTR_VER,
                    MemeDdbConstants.EXPR_NAME_NAME, MemeDdbConstants.ATTR_NAME,
                    MemeDdbConstants.EXPR_NAME_DESCRIPTION, MemeDdbConstants.ATTR_DESCRIPTION,
                    MemeDdbConstants.EXPR_NAME_UPDATED_AT, MemeDdbConstants.ATTR_UPDATED_AT))
            .expressionAttributeValues(
                Map.of(
                    MemeDdbConstants.EXPR_VALUE_NAME,
                    AttributeValue.builder().s(command.getName()).build(),
                    MemeDdbConstants.EXPR_VALUE_DESCRIPTION,
                    AttributeValue.builder().s(command.getDescription()).build(),
                    MemeDdbConstants.EXPR_VALUE_UPDATED_AT,
                    AttributeValue.builder().n(String.valueOf(now.toEpochMilli())).build(),
                    MemeDdbConstants.EXPR_VALUE_VER,
                    AttributeValue.builder().n(String.valueOf(command.getVer())).build(),
                    MemeDdbConstants.EXPR_VALUE_VER_INC,
                    AttributeValue.builder().n("1").build()))
            .returnValues(ReturnValue.ALL_NEW)
            .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
            .build();

    // 3) DDB update
    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(req);

      if (response.attributes() == null || response.attributes().isEmpty()) {
        throw new MemeCustomException(MemeExceptionCode.NOT_FOUND);
      }

      // 4) 최신화된 Meme 반환
      return MemeRecordMapper.toMeme(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new MemeCustomException(MemeExceptionCode.CONFLICT);
    }
  }

  @Override
  public Meme softDelete(DeleteMemeCommand command, Instant now) {
    // 1) 삭제 요청 검증
    validator.validateSoftDelete(command, now);

    // 2) Soft Delete 요청
    UpdateItemRequest req =
        UpdateItemRequest.builder()
            .tableName(memeTable)
            .key(Map.of(MemeDdbConstants.ATTR_ID, getAttributeId(command.getId())))
            .updateExpression(MemeDdbConstants.EXPR_UPDATE_SOFT_DELETE_MEME)
            .conditionExpression(MemeDdbConstants.EXPR_CONDITION_EXISTS_ID_AND_NOT_DELETED_AND_VER)
            .expressionAttributeNames(
                Map.of(
                    MemeDdbConstants.EXPR_NAME_PK, MemeDdbConstants.ATTR_ID,
                    MemeDdbConstants.EXPR_NAME_VER, MemeDdbConstants.ATTR_VER,
                    MemeDdbConstants.EXPR_NAME_UPDATED_AT, MemeDdbConstants.ATTR_UPDATED_AT,
                    MemeDdbConstants.EXPR_NAME_IS_DELETED, MemeDdbConstants.ATTR_IS_DELETED,
                    MemeDdbConstants.EXPR_NAME_DELETED_AT, MemeDdbConstants.ATTR_DELETED_AT,
                    MemeDdbConstants.EXPR_STATUS, MemeDdbConstants.ATTR_STATUS))
            .expressionAttributeValues(
                Map.of(
                    MemeDdbConstants.EXPR_VALUE_UPDATED_AT,
                    AttributeValue.builder().n(String.valueOf(now.toEpochMilli())).build(),
                    MemeDdbConstants.EXPR_VALUE_IS_DELETED,
                    AttributeValue.builder().bool(true).build(),
                    MemeDdbConstants.EXPR_VALUE_DELETED_AT,
                    AttributeValue.builder().n(String.valueOf(now.toEpochMilli())).build(),
                    MemeDdbConstants.EXPR_VALUE_STATUS,
                    AttributeValue.builder().s(MemeStatus.DELETED.getCode()).build(),
                    MemeDdbConstants.EXPR_VALUE_FALSE,
                    AttributeValue.builder().bool(false).build(),
                    MemeDdbConstants.EXPR_VALUE_VER,
                    AttributeValue.builder().n(String.valueOf(command.getVer())).build(),
                    MemeDdbConstants.EXPR_VALUE_VER_INC,
                    AttributeValue.builder().n("1").build()))
            .returnValues(ReturnValue.ALL_NEW)
            .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
            .build();

    // 3) DDB update
    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(req);
      return MemeRecordMapper.toMeme(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new MemeCustomException(MemeExceptionCode.CONFLICT);
    }
  }

  @Override
  public Meme restore(DeleteMemeCommand command, Instant now) {
    // 1) 복원 요청 검증
    validator.validateRestore(command, now);

    // 2) Restore 요청
    UpdateItemRequest req =
        UpdateItemRequest.builder()
            .tableName(memeTable)
            .key(Map.of(MemeDdbConstants.ATTR_ID, getAttributeId(command.getId())))
            .updateExpression(MemeDdbConstants.EXPR_UPDATE_RESTORE_MEME)
            .conditionExpression(MemeDdbConstants.EXPR_CONDITION_EXISTS_ID_AND_DELETED_TRUE_AND_VER)
            .expressionAttributeNames(
                Map.of(
                    MemeDdbConstants.EXPR_NAME_PK, MemeDdbConstants.ATTR_ID,
                    MemeDdbConstants.EXPR_NAME_VER, MemeDdbConstants.ATTR_VER,
                    MemeDdbConstants.EXPR_NAME_UPDATED_AT, MemeDdbConstants.ATTR_UPDATED_AT,
                    MemeDdbConstants.EXPR_NAME_IS_DELETED, MemeDdbConstants.ATTR_IS_DELETED,
                    MemeDdbConstants.EXPR_NAME_DELETED_AT, MemeDdbConstants.ATTR_DELETED_AT))
            .expressionAttributeValues(
                Map.of(
                    MemeDdbConstants.EXPR_VALUE_UPDATED_AT,
                    AttributeValue.builder().n(String.valueOf(now.toEpochMilli())).build(),
                    MemeDdbConstants.EXPR_VALUE_IS_DELETED,
                    AttributeValue.builder().bool(false).build(),
                    MemeDdbConstants.EXPR_VALUE_TRUE,
                    AttributeValue.builder().bool(true).build(),
                    MemeDdbConstants.EXPR_VALUE_VER,
                    AttributeValue.builder().n(String.valueOf(command.getVer())).build(),
                    MemeDdbConstants.EXPR_VALUE_VER_INC,
                    AttributeValue.builder().n("1").build()))
            .returnValues(ReturnValue.ALL_NEW)
            .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
            .build();

    // 3) DDB update
    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(req);
      return MemeRecordMapper.toMeme(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new MemeCustomException(MemeExceptionCode.CONFLICT);
    }
  }

  private AttributeValue getAttributeId(String id) {
    return AttributeValue.builder().s(id).build();
  }
}
