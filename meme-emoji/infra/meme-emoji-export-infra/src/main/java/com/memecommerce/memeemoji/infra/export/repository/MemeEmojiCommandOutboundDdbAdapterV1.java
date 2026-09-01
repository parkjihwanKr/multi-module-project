package com.memecommerce.memeemoji.infra.export.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.infra.ddb.constants.MemeEmojiDdbExpressions;
import com.memecommerce.memeemoji.infra.ddb.mapper.MemeEmojiRecordMapper;
import com.memecommerce.memeemoji.infra.ddb.schema.MemeEmojiDdbSchema;
import com.memecommerce.memeemoji.infra.ddb.support.MemeEmojiRepositorySupport;
import com.memecommerce.memeemoji.infra.export.validator.MemeEmojiOutboundValidator;
import com.memecommerce.memeemoji.infra.mapper.CreateMemeEmojiItemMapper;
import com.memecommerce.memeemoji.domain.factory.MemeEmojiFactory;
import com.memecommerce.memeemoji.port.export.usecase.command.CreateMemeEmojiDraftCommand;
import java.util.UUID;
import com.memecommerce.memeemoji.port.export.usecase.command.PatchMemeEmojiPackStatusCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class MemeEmojiCommandOutboundDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final MemeEmojiOutboundValidator validator;

  public MemeEmojiCommandOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table,
      MemeEmojiOutboundValidator validator) {
    this.dynamoDbClient = MemeEmojiRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = MemeEmojiRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  public MemeEmojiPack patchStatus(PatchMemeEmojiPackStatusCommand command, Instant now) {
    validator.validateId(command.getId());
    requireText("previousStatus", command.getPreviousStatus());
    requireText("nextStatus", command.getNextStatus());
    if (now == null) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "now");
    }

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(MemeEmojiRepositorySupport.pk(command.getId()))
        .conditionExpression(MemeEmojiDdbExpressions.conditionExistId()
            + " AND #status = :previousStatus")
        .updateExpression("SET #status = :nextStatus, #updatedAt = :updatedAt ADD #ver :one")
        .expressionAttributeNames(Map.of(
            "#status", MemeEmojiDdbSchema.FIELD_STATUS,
            "#updatedAt", MemeEmojiDdbSchema.FIELD_UPDATED_AT,
            "#ver", MemeEmojiDdbSchema.FIELD_VER))
        .expressionAttributeValues(Map.of(
            ":previousStatus", AttributeValue.fromS(command.getPreviousStatus()),
            ":nextStatus", AttributeValue.fromS(command.getNextStatus()),
            ":updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())),
            ":one", AttributeValue.fromN("1")))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return MemeEmojiRecordMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException e) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_FOUND);
    }
  }

  public void createDraft(CreateMemeEmojiDraftCommand command, Instant now) {
    MemeEmojiPack draft = new MemeEmojiFactory().createInitialDraft(
        UUID.randomUUID().toString(), command.getSub(), command.getMemeId(), command.getEmojiPackId(),
        command.getEmojiIllustrator(), command.getName(), command.getDescription(), now);
    try {
      dynamoDbClient.putItem(PutItemRequest.builder()
          .tableName(table)
          .item(CreateMemeEmojiItemMapper.toItem(draft))
          .conditionExpression(MemeEmojiDdbExpressions.conditionCreateDraft())
          .expressionAttributeNames(MemeEmojiDdbExpressions.namesForCreateDraft())
          .build());
    } catch (ConditionalCheckFailedException e) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.DRAFT_ALREADY_EXISTS);
    }
  }

  private static void requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }
}
