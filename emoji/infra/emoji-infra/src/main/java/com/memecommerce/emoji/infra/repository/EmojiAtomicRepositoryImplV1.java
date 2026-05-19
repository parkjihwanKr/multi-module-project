package com.memecommerce.emoji.infra.repository;

import static com.memecommerce.emoji.infra.constants.EmojiConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.ID;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.constants.EmojiConstants;
import com.memecommerce.emoji.infra.constants.EmojiDdbConstants;
import com.memecommerce.emoji.infra.mapper.CreateEmojiItemMapper;
import com.memecommerce.emoji.infra.mapper.GetEmojiItemMapper;
import com.memecommerce.emoji.infra.mapper.PatchEmojiItemMapper;
import com.memecommerce.emoji.port.repository.EmojiAtomicRepositoryV1;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class EmojiAtomicRepositoryImplV1 implements EmojiAtomicRepositoryV1 {
  private final String emojiTable;
  private final DynamoDbClient dynamoDbClient;

  public EmojiAtomicRepositoryImplV1(String emojiTable, DynamoDbClient dynamoDbClient) {
    this.emojiTable = emojiTable;
    this.dynamoDbClient = dynamoDbClient;
  }

  @Override
  public void create(EmojiPack emojiPack) {
    Map<String, AttributeValue> item = CreateEmojiItemMapper.toItem(emojiPack);

    PutItemRequest putItemRequest = PutItemRequest.builder()
        .tableName(emojiTable)
        .item(item)
        .conditionExpression(CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
        .build();

    dynamoDbClient.putItem(putItemRequest);
  }

  @Override
  public EmojiPack patch(PatchEmojiPackCommand command, Instant now) {
    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(emojiTable)
        .key(pk(command.getId()))
        .updateExpression(EmojiDdbConstants.UPDATE_PATCH_EMOJI)
        .conditionExpression(EmojiDdbConstants.CONDITION_EXISTS_ID)
        .expressionAttributeNames(
            Map.of(
                EmojiDdbConstants.NAME_ID, ID,
                EmojiDdbConstants.NAME_STATUS, EmojiConstants.STATUS,
                EmojiDdbConstants.NAME_NAME, EmojiConstants.NAME,
                EmojiDdbConstants.NAME_DESCRIPTION, EmojiConstants.DESCRIPTION,
                EmojiDdbConstants.NAME_PRIMARY_IMAGE_KEY, EmojiConstants.PRIMARY_IMAGE_KEY,
                EmojiDdbConstants.NAME_EMOJI_IMAGE_REFS, EmojiConstants.EMOJI_IMAGE_REFS,
                EmojiDdbConstants.NAME_UPDATED_AT, EmojiConstants.UPDATED_AT,
                EmojiDdbConstants.NAME_VER, EmojiConstants.VER
            )
        )
        .expressionAttributeValues(
            Map.of(
                EmojiDdbConstants.VALUE_PENDING, AttributeValue.fromS(EmojiStatus.PENDING.getCode()),
                EmojiDdbConstants.VALUE_NAME, AttributeValue.fromS(command.getName()),
                EmojiDdbConstants.VALUE_DESCRIPTION,
                AttributeValue.fromS(PatchEmojiItemMapper.nullToEmpty(command.getDescription())),
                EmojiDdbConstants.VALUE_PRIMARY_IMAGE_KEY, AttributeValue.fromS(
                    PatchEmojiItemMapper.nullToEmpty(
                        PatchEmojiItemMapper.resolvePrimaryImageKey(command.getEmojiImageRefList())
                    )
                ),
                EmojiDdbConstants.VALUE_EMOJI_IMAGE_REFS, AttributeValue.builder()
                    .l(PatchEmojiItemMapper.toEmojiImageRefAttributeValues(
                        command.getEmojiImageRefList()))
                    .build(),
                EmojiDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromS(now.toString()),
                EmojiDdbConstants.VALUE_VER_INC, AttributeValue.fromN("1")
            )
        )
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = dynamoDbClient.updateItem(req);
      return GetEmojiItemMapper.toEmoji(res.attributes());
    } catch (ConditionalCheckFailedException ccfe) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    }
  }

  @Override
  public EmojiPack approve(String id, Instant now) {
    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(emojiTable)
        .key(pk(id))
        .updateExpression(EmojiDdbConstants.APPROVE_EMOJI)
        .conditionExpression(EmojiDdbConstants.CONDITION_EXISTS_ID_AND_STATUS_PENDING)
        // fields : prefix '#'
        .expressionAttributeNames(
            Map.of(
                EmojiDdbConstants.NAME_ID, ID,
                EmojiDdbConstants.NAME_STATUS, EmojiConstants.STATUS,
                EmojiDdbConstants.NAME_UPDATED_AT, EmojiConstants.UPDATED_AT,
                EmojiDdbConstants.NAME_VER, EmojiConstants.VER
            )
        )
        // value : prefix ':'
        .expressionAttributeValues(
            Map.of(
                EmojiDdbConstants.VALUE_PENDING, AttributeValue.fromS(EmojiStatus.PENDING.getCode()),
                EmojiDdbConstants.VALUE_ACTIVE, AttributeValue.fromS(EmojiStatus.ACTIVE.getCode()),
                EmojiDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromS(now.toString()),
                EmojiDdbConstants.VALUE_VER_INC, AttributeValue.fromN("1")
            )
        )
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = dynamoDbClient.updateItem(req);
      return GetEmojiItemMapper.toEmoji(res.attributes());
    } catch (ConditionalCheckFailedException ccfe) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    }
  }

  @Override
  public void softDelete(String id, Instant now){
    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(emojiTable)
        .key(pk(id))
        .updateExpression(EmojiDdbConstants.SOFT_DELETE_EMOJI)
        // false 상태의 Emoji만 softDelete가 가능해야하기에
        .conditionExpression(
            EmojiDdbConstants.CONDITION_EXISTS_ID_AND_IS_DELETED_FALSE_AND_NOT_STATUS_DELETE)
        // fields : prefix '#'
        .expressionAttributeNames(
            Map.of(
                EmojiDdbConstants.NAME_ID, ID,
                EmojiDdbConstants.NAME_STATUS, EmojiConstants.STATUS,
                EmojiDdbConstants.NAME_IS_DELETED, EmojiConstants.IS_DELETED,
                EmojiDdbConstants.NAME_DELETED_AT, EmojiConstants.DELETED_AT,
                EmojiDdbConstants.NAME_UPDATED_AT, EmojiConstants.UPDATED_AT,
                EmojiDdbConstants.NAME_VER, EmojiConstants.VER
            )
        )
        // value : prefix ':'
        .expressionAttributeValues(
            Map.of(
                EmojiDdbConstants.VALUE_DELETE, AttributeValue.fromS(EmojiStatus.DELETE.getCode()),
                EmojiDdbConstants.VALUE_TRUE, AttributeValue.fromBool(Boolean.TRUE),
                EmojiDdbConstants.VALUE_DELETE_AT, AttributeValue.fromS(now.toString()),
                EmojiDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromS(now.toString()),
                EmojiDdbConstants.VALUE_VER_INC, AttributeValue.fromN("1")
            )
        )
        .build();

    try {
      dynamoDbClient.updateItem(req);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    }
  }

  @Override
  public void restore(String id, Instant now) {
    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(emojiTable)
        .key(pk(id))
        .updateExpression(EmojiDdbConstants.RESTORE_EMOJI)
        .conditionExpression(
            EmojiDdbConstants.CONDITION_EXISTS_ID_AND_IS_DELETED_TRUE_AND_STATUS_DELETE)
        // fields : prefix '#'
        .expressionAttributeNames(
            Map.of(
                EmojiDdbConstants.NAME_ID, ID,
                EmojiDdbConstants.NAME_STATUS, EmojiConstants.STATUS,
                EmojiDdbConstants.NAME_IS_DELETED, EmojiConstants.IS_DELETED,
                EmojiDdbConstants.NAME_DELETED_AT, EmojiConstants.DELETED_AT,
                EmojiDdbConstants.NAME_UPDATED_AT, EmojiConstants.UPDATED_AT,
                EmojiDdbConstants.NAME_VER, EmojiConstants.VER
            )
        )
        // value : prefix ':'
        .expressionAttributeValues(
            Map.of(
                EmojiDdbConstants.VALUE_DELETE, AttributeValue.fromS(EmojiStatus.DELETE.getCode()),
                EmojiDdbConstants.VALUE_PENDING, AttributeValue.fromS(EmojiStatus.PENDING.getCode()),
                EmojiDdbConstants.VALUE_FALSE, AttributeValue.fromBool(Boolean.FALSE),
                EmojiDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromS(now.toString()),
                EmojiDdbConstants.VALUE_VER_INC, AttributeValue.fromN("1")
            )
        )
        .build();

    try {
      dynamoDbClient.updateItem(req);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    }
  }

  private Map<String, AttributeValue> pk(String id) {
    Map<String, AttributeValue> key = new HashMap<>();
    key.put(ID, AttributeValue.fromS(id));
    return key;
  }
}