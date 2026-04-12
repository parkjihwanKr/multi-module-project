package com.memecommerce.memeemoji.infra.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants;
import com.memecommerce.memeemoji.infra.mapper.CreateMemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiRecordMapper;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.repository.MemeEmojiAtomicRepositoryV1;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiDraftCommand;
import java.time.Instant;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

@RequiredArgsConstructor
public class MemeEmojiAtomicRepositoryImplV1 implements MemeEmojiAtomicRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final MemeEmojiValidator validator;

  @Override
  public void createDraft(MemeEmoji memeEmoji) {
    validator.validateCreate(memeEmoji);

    Map<String, AttributeValue> item = CreateMemeEmojiItemMapper.toItem(memeEmoji);

    PutItemRequest putItemRequest = PutItemRequest.builder()
        .tableName(table)
        .item(item)
        .conditionExpression(MemeEmojiDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
        .build();

    dynamoDbClient.putItem(putItemRequest);
  }

  @Override
  public MemeEmoji approve(String id, Instant now) {
    validator.validateApprove(id, now);

    Map<String, AttributeValue> key = Map.of(
        MemeEmojiDdbConstants.FIELD_ID, AttributeValue.builder().s(id).build());

    Map<String, AttributeValue> expressionAttributeValues = Map.of(
        MemeEmojiDdbConstants.VALUE_PENDING,
        AttributeValue.builder().s(MemeEmojiDdbConstants.STATUS_PENDING).build(),
        MemeEmojiDdbConstants.VALUE_APPROVED,
        AttributeValue.builder().s(MemeEmojiDdbConstants.STATUS_APPROVED).build(),
        MemeEmojiDdbConstants.VALUE_UPDATED_AT,
        AttributeValue.builder().s(now.toString()).build(),
        MemeEmojiDdbConstants.VALUE_VER_INC,
        AttributeValue.builder().n("1").build());

    UpdateItemRequest updateItemRequest = UpdateItemRequest.builder()
        .tableName(table)
        .key(key)
        .updateExpression(MemeEmojiDdbConstants.APPROVE_MEME_EMOJI)
        .conditionExpression(MemeEmojiDdbConstants.CONDITION_EXISTS_ID_AND_STATUS_PENDING)
        .expressionAttributeNames(MemeEmojiDdbConstants.APPROVE_EXPRESSION_ATTRIBUTE_NAMES)
        .expressionAttributeValues(expressionAttributeValues)
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    UpdateItemResponse updateItemResponse = dynamoDbClient.updateItem(updateItemRequest);
    return MemeEmojiRecordMapper.toDomain(updateItemResponse.attributes());
  }

  @Override
  public MemeEmoji reject(RejectMemeEmojiDraftCommand command, Instant now) {
    validator.validateReject(command.getId(), command.getReason(), now);

    Map<String, AttributeValue> key = Map.of(
        MemeEmojiDdbConstants.FIELD_ID, AttributeValue.builder().s(command.getId()).build());

    Map<String, AttributeValue> expressionAttributeValues = Map.of(
        MemeEmojiDdbConstants.VALUE_PENDING,
        AttributeValue.builder().s(MemeEmojiDdbConstants.STATUS_PENDING).build(),
        MemeEmojiDdbConstants.VALUE_REJECTED,
        AttributeValue.builder().s(MemeEmojiDdbConstants.STATUS_REJECTED).build(),
        MemeEmojiDdbConstants.VALUE_REASON,
        AttributeValue.builder().s(command.getReason()).build(),
        MemeEmojiDdbConstants.VALUE_UPDATED_AT,
        AttributeValue.builder().s(now.toString()).build(),
        MemeEmojiDdbConstants.VALUE_VER_INC,
        AttributeValue.builder().n("1").build());

    UpdateItemRequest updateItemRequest = UpdateItemRequest.builder()
        .tableName(table)
        .key(key)
        .updateExpression(MemeEmojiDdbConstants.REJECT_MEME_EMOJI)
        .conditionExpression(MemeEmojiDdbConstants.CONDITION_EXISTS_ID_AND_STATUS_PENDING)
        .expressionAttributeNames(MemeEmojiDdbConstants.REJECT_EXPRESSION_ATTRIBUTE_NAMES)
        .expressionAttributeValues(expressionAttributeValues)
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    UpdateItemResponse response = dynamoDbClient.updateItem(updateItemRequest);
    return MemeEmojiRecordMapper.toDomain(response.attributes());
  }

  @Override
  public MemeEmoji create(CreateMemeEmojiCommand command, Instant now) {
    validator.validateId(command.getId());
    validator.validateOwnerSub(command.getOwnerSub());

    Map<String, AttributeValue> key = Map.of(
        MemeEmojiDdbConstants.FIELD_ID, AttributeValue.builder().s(command.getId()).build());

    Map<String, AttributeValue> expressionAttributeValues = Map.of(
        MemeEmojiDdbConstants.VALUE_OWNER_SUB,
        AttributeValue.builder().s(command.getOwnerSub()).build(),
        MemeEmojiDdbConstants.VALUE_PENDING,
        AttributeValue.builder().s(MemeEmojiDdbConstants.STATUS_PENDING).build(),
        MemeEmojiDdbConstants.VALUE_UPDATED_AT,
        AttributeValue.builder().s(now.toString()).build(),
        MemeEmojiDdbConstants.VALUE_NULL,
        AttributeValue.builder().nul(true).build(),
        MemeEmojiDdbConstants.VALUE_FALSE,
        AttributeValue.builder().bool(false).build(),
        MemeEmojiDdbConstants.VALUE_VER_INC,
        AttributeValue.builder().n("1").build());

    UpdateItemRequest updateItemRequest = UpdateItemRequest.builder()
        .tableName(table)
        .key(key)
        .updateExpression(MemeEmojiDdbConstants.CREATE_MEME_EMOJI)
        .conditionExpression(MemeEmojiDdbConstants.CONDITION_CREATE_MEME_EMOJI)
        .expressionAttributeNames(MemeEmojiDdbConstants.CREATE_EXPRESSION_ATTRIBUTE_NAMES)
        .expressionAttributeValues(expressionAttributeValues)
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    UpdateItemResponse response = dynamoDbClient.updateItem(updateItemRequest);
    return MemeEmojiRecordMapper.toDomain(response.attributes());
  }
}
