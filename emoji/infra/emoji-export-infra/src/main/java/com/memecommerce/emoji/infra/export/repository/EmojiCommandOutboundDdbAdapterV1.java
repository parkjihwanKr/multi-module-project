package com.memecommerce.emoji.infra.export.repository;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.ddb.constants.EmojiDdbExpressions;
import com.memecommerce.emoji.infra.ddb.constants.EmojiDdbTokens;
import com.memecommerce.emoji.infra.ddb.mapper.EmojiItemMapper;
import com.memecommerce.emoji.infra.ddb.schema.EmojiDdbSchema;
import com.memecommerce.emoji.infra.ddb.support.EmojiRepositorySupport;
import com.memecommerce.emoji.infra.export.validator.EmojiQueryOutboundValidator;
import com.memecommerce.emoji.port.export.usecase.command.PatchEmojiPackStatusCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class EmojiCommandOutboundDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final EmojiQueryOutboundValidator validator;

  public EmojiCommandOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table,
      EmojiQueryOutboundValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.validator = validator;
  }

  public EmojiPack patchStatus(PatchEmojiPackStatusCommand command, Instant now) {
    validator.requireNonBlank("id", command.getId());
    validator.requireNonBlank("previousStatus", command.getPreviousStatus());
    validator.requireNonBlank("nextStatus", command.getNextStatus());
    validator.requireNonNull("now", now);

    EmojiPackStatus previousStatus = EmojiPackStatus.from(command.getPreviousStatus());
    EmojiPackStatus nextStatus = EmojiPackStatus.from(command.getNextStatus());
    if (!previousStatus.canTransitTo(nextStatus)) {
      throw new EmojiCustomException(EmojiExceptionCode.NOT_ALLOW_UPDATE_STATUS);
    }

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(EmojiRepositorySupport.pk(command.getId()))
        .conditionExpression(EmojiDdbExpressions.conditionExistsId()
            + " AND " + EmojiDdbTokens.NAME_STATUS + " = :expectedStatus")
        .updateExpression("SET " + EmojiDdbTokens.NAME_STATUS + " = " + EmojiDdbTokens.VALUE_STATUS
            + ", " + EmojiDdbTokens.NAME_UPDATED_AT + " = " + EmojiDdbTokens.VALUE_UPDATED_AT
            + " ADD " + EmojiDdbTokens.NAME_VER + " " + EmojiDdbTokens.VALUE_ONE)
        .expressionAttributeNames(Map.of(
            EmojiDdbTokens.NAME_ID, EmojiDdbSchema.FIELD_ID,
            EmojiDdbTokens.NAME_STATUS, EmojiDdbSchema.FIELD_STATUS,
            EmojiDdbTokens.NAME_UPDATED_AT, EmojiDdbSchema.FIELD_UPDATED_AT,
            EmojiDdbTokens.NAME_VER, EmojiDdbSchema.FIELD_VER))
        .expressionAttributeValues(Map.of(
            ":expectedStatus", AttributeValue.fromS(previousStatus.getCode()),
            EmojiDdbTokens.VALUE_STATUS, AttributeValue.fromS(nextStatus.getCode()),
            EmojiDdbTokens.VALUE_UPDATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())),
            EmojiDdbTokens.VALUE_ONE, AttributeValue.fromN("1")))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return EmojiItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException e) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }
}
