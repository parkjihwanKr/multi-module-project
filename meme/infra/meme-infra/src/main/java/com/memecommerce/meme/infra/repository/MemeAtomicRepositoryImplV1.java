package com.memecommerce.meme.infra.repository;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.entity.MemeStatus;
import com.memecommerce.meme.domain.exception.MemeCustomException;
import com.memecommerce.meme.domain.exception.MemeExceptionCode;
import com.memecommerce.meme.infra.constants.MemeConstants;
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

  public MemeAtomicRepositoryImplV1(String memeTable, DynamoDbClient dynamoDbClient) {
    if (memeTable == null || memeTable.isEmpty()) {
      throw new MemeCustomException(MemeExceptionCode.REQUIRED_TABLE);
    }
    this.memeTable = memeTable;
    this.dynamoDbClient = dynamoDbClient;
  }

  @Override
  public void create(Meme meme) {
    // 1) 최소 검증
    if (meme == null)
      throw new MemeCustomException(MemeExceptionCode.REQUIRED_FIELDS, "meme");
    validateFields(meme.getId(), meme.getName(), meme.getDescription());

    // 2) 밈 생성 요청
    PutItemRequest req = PutItemRequest.builder()
        .tableName(memeTable)
        .item(toItem(meme))
        .conditionExpression("attribute_not_exists(#pk)")
        .expressionAttributeNames(Map.of("#pk", MemeConstants.ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 3) DDB put
    dynamoDbClient.putItem(req);
  }

  @Override
  public Meme patch(PatchMemeCommand command) {
    // 1) 최소 검증
    if (command == null)
      throw new MemeCustomException(MemeExceptionCode.REQUIRED_FIELDS, "command");
    validateFields(command.getId(), command.getName(), command.getDescription());
    if (command.getNow() == null)
      throw new MemeCustomException(MemeExceptionCode.REQUIRED_FIELDS, "now");

    // 2) 밈 수정 요청
    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(memeTable)
        .key(Map.of(MemeConstants.ID, getAttributeId(command.getId())))
        .updateExpression("SET #name = :name, #description = :description, #updatedAt = :updatedAt")
        .conditionExpression("attribute_exists(#pk)")
        .expressionAttributeNames(Map.of(
            "#pk", MemeConstants.ID,
            "#name", MemeConstants.NAME,
            "#description", MemeConstants.DESCRIPTION,
            "#updatedAt", MemeConstants.UPDATED_AT
        ))
        .expressionAttributeValues(Map.of(
            ":name", AttributeValue.builder().s(command.getName()).build(),
            ":description", AttributeValue.builder().s(command.getDescription()).build(),
            ":updatedAt", AttributeValue.builder()
                .n(String.valueOf(command.getNow().toEpochMilli()))
                .build()
        ))
        .returnValues(ReturnValue.ALL_NEW)
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 3) DDB Update
    UpdateItemResponse response = dynamoDbClient.updateItem(req);

    if (response.attributes() == null || response.attributes().isEmpty()) {
      throw new MemeCustomException(MemeExceptionCode.NOT_FOUND);
    }

    // 4) 최신화된 Meme으로 반환
    return toMeme(response.attributes());
  }

  @Override
  public Meme softDelete(DeleteMemeCommand command) {
    // 1) command 검증
    if (!command.isFlags())
      throw new MemeCustomException(MemeExceptionCode.BAD_REQUEST_DELETE_ACTION,
          "Your request command isDeleted : false, but this action is softDelete action.");

    // 2) Delete 액션이더라도, Patch Request : 진짜 DB에서 삭제를 원하는 것이 아님.
    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(memeTable)
        .key(Map.of(MemeConstants.ID, getAttributeId(command.getId())))
        .updateExpression(
            "SET #updatedAt = :updatedAt, #isDeleted = :isDeleted, #deletedAt = :deletedAt")
        .conditionExpression(
            "attribute_exists(#pk) AND (attribute_not_exists(#isDeleted) OR #isDeleted = :false)")
        .expressionAttributeNames(Map.of(
            "#pk", MemeConstants.ID,
            "#updatedAt", MemeConstants.UPDATED_AT,
            "#isDeleted", MemeConstants.IS_DELETED,
            "#deletedAt", MemeConstants.DELETED_AT
        ))
        .expressionAttributeValues(Map.of(
            ":updatedAt", AttributeValue.builder()
                .n(String.valueOf(command.getNow().toEpochMilli()))
                .build(),
            ":isDeleted", AttributeValue.builder()
                .bool(true)
                .build(),
            ":deletedAt", AttributeValue.builder()
                .n(String.valueOf(command.getNow().toEpochMilli()))
                .build(),
            ":false", AttributeValue.builder()
                .bool(false)
                .build()
        ))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    // 3) DDB Update
    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(req);
      return toMeme(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new MemeCustomException(MemeExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public Meme restore(DeleteMemeCommand command) {
    if (command.isFlags()) {
      throw new MemeCustomException(
          MemeExceptionCode.BAD_REQUEST_DELETE_ACTION,
          "restore action requires isDeleted=false.");
    }

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(memeTable)
        .key(Map.of(MemeConstants.ID, getAttributeId(command.getId())))
        .updateExpression(
            "SET #updatedAt = :updatedAt, #isDeleted = :isDeleted REMOVE #deletedAt")
        .conditionExpression("attribute_exists(#pk) AND #isDeleted = :true")
        .expressionAttributeNames(Map.of(
            "#pk", MemeConstants.ID,
            "#updatedAt", MemeConstants.UPDATED_AT,
            "#isDeleted", MemeConstants.IS_DELETED,
            "#deletedAt", MemeConstants.DELETED_AT
        ))
        .expressionAttributeValues(Map.of(
            ":updatedAt", AttributeValue.builder()
                .n(String.valueOf(command.getNow().toEpochMilli()))
                .build(),
            ":isDeleted", AttributeValue.builder()
                .bool(false)
                .build(),
            ":true", AttributeValue.builder()
                .bool(true)
                .build()
        ))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(req);
      return toMeme(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new MemeCustomException(MemeExceptionCode.NOT_FOUND);
    }
  }

  private Map<String, AttributeValue> toItem(Meme meme) {
    return Map.of(
        MemeConstants.ID, AttributeValue.builder().s(meme.getId()).build(),
        MemeConstants.OWNER_SUB, AttributeValue.builder().s(meme.getOwnerSub()).build(),
        MemeConstants.NAME, AttributeValue.builder().s(meme.getName()).build(),
        MemeConstants.DESCRIPTION, AttributeValue.builder().s(meme.getDescription()).build(),
        MemeConstants.HIGHLIGHT, AttributeValue.builder().bool(meme.getHighlight()).build(),
        MemeConstants.STATUS, AttributeValue.builder().s(meme.getStatus().name()).build(),
        MemeConstants.CREATED_AT, AttributeValue.builder()
            .n(String.valueOf(meme.getCreatedAt().toEpochMilli()))
            .build(),
        MemeConstants.UPDATED_AT, AttributeValue.builder()
            .n(String.valueOf(meme.getUpdatedAt().toEpochMilli()))
            .build()
    );
  }

  private Meme toMeme(Map<String, AttributeValue> item) {
    return Meme.Builder.builder()
        .id(readString(item, MemeConstants.ID))
        .ownerSub(readString(item, MemeConstants.OWNER_SUB))
        .name(readString(item, MemeConstants.NAME))
        .description(readString(item, MemeConstants.DESCRIPTION))
        .highlight(readBoolean(item, MemeConstants.HIGHLIGHT))
        .status(MemeStatus.valueOf(readString(item, MemeConstants.STATUS)))
        .createdAt(readInstant(item, MemeConstants.CREATED_AT))
        .updatedAt(readInstant(item, MemeConstants.UPDATED_AT))
        .build();
  }

  private String readString(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null ? null : value.s();
  }

  private boolean readBoolean(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value != null && Boolean.TRUE.equals(value.bool());
  }

  private Instant readInstant(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null ? null : Instant.ofEpochMilli(Long.parseLong(value.n()));
  }

  private void validateFields(String id, String name, String description) {
    if (id == null || id.isBlank())
      throw new MemeCustomException(MemeExceptionCode.REQUIRED_FIELDS, "id");
    if (name == null || name.isBlank())
      throw new MemeCustomException(MemeExceptionCode.REQUIRED_FIELDS, "name");
    if (description == null || description.isBlank())
      throw new MemeCustomException(MemeExceptionCode.REQUIRED_FIELDS, "description");
  }

  private AttributeValue getAttributeId(String id){
    return AttributeValue.builder().s(id).build();
  }
}