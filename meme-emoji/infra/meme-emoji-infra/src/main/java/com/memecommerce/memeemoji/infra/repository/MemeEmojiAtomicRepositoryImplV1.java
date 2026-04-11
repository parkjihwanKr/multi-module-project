package com.memecommerce.memeemoji.infra.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants;
import com.memecommerce.memeemoji.infra.mapper.CreateMemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiRecordMapper;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.repository.MemeEmojiAtomicRepositoryV1;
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
  public void create(MemeEmoji memeEmoji){
    // 1) 저장 가능한 MemeEmoji인지 검증
    validator.validateCreate(memeEmoji);

    // 2) DDB 저장 아이템으로 변환
    Map<String, AttributeValue> item = CreateMemeEmojiItemMapper.toItem(memeEmoji);

    // 3) DDB PutItemRequest
    PutItemRequest putItemRequest = PutItemRequest.builder()
        .tableName(table)
        .item(item)
        .conditionExpression(MemeEmojiDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
        .build();

    // 4) 저장 요청
    dynamoDbClient.putItem(putItemRequest);
  }

  @Override
  public MemeEmoji approve(String id, Instant now){
    // 1) 승인 가능한 요청인지 검증
    validator.validateApprove(id, now);

    // 2) key 생성
    Map<String, AttributeValue> key = Map.of(
        MemeEmojiDdbConstants.FIELD_ID, AttributeValue.builder().s(id).build());

    // 3) expression attribute values 생성
    Map<String, AttributeValue> expressionAttributeValues = Map.of(
        MemeEmojiDdbConstants.VALUE_APPROVED,
        AttributeValue.builder().s(MemeEmojiDdbConstants.STATUS_APPROVED).build(),
        MemeEmojiDdbConstants.VALUE_UPDATED_AT,
        AttributeValue.builder().s(now.toString()).build(),
        MemeEmojiDdbConstants.VALUE_VER_INC,
        AttributeValue.builder().n("1").build());

    // 4) 승인 요청
    UpdateItemRequest updateItemRequest = UpdateItemRequest.builder()
        .tableName(table)
        .key(key)
        .updateExpression(MemeEmojiDdbConstants.APPROVE_MEME_EMOJI)
        .conditionExpression(MemeEmojiDdbConstants.CONDITION_EXISTS_ID_AND_STATUS_PENDING)
        .expressionAttributeNames(MemeEmojiDdbConstants.APPROVE_EXPRESSION_ATTRIBUTE_NAMES)
        .expressionAttributeValues(expressionAttributeValues)
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    // 5) 승인 결과 반환
    UpdateItemResponse updateItemResponse = dynamoDbClient.updateItem(updateItemRequest);
    return MemeEmojiRecordMapper.toDomain(updateItemResponse.attributes());
  }

  @Override
  public MemeEmoji reject(RejectMemeEmojiDraftCommand command, Instant now){
    // 1) 거절 가능한 요청인지 검증
    validator.validateReject(command.getId(), command.getReason(), now);

    // 2) key 생성
    Map<String, AttributeValue> key = Map.of(
        MemeEmojiDdbConstants.FIELD_ID, AttributeValue.builder().s(command.getId()).build());

    // 3) expression attribute values 생성
    Map<String, AttributeValue> expressionAttributeValues = Map.of(
        MemeEmojiDdbConstants.VALUE_REJECTED,
        AttributeValue.builder().s(MemeEmojiDdbConstants.STATUS_REJECTED).build(),
        MemeEmojiDdbConstants.VALUE_UPDATED_AT,
        AttributeValue.builder().s(now.toString()).build(),
        MemeEmojiDdbConstants.VALUE_VER_INC,
        AttributeValue.builder().n("1").build());

    // 4) 거절 요청
    UpdateItemRequest updateItemRequest = UpdateItemRequest.builder()
        .tableName(table)
        .key(key)
        .updateExpression(MemeEmojiDdbConstants.REJECT_MEME_EMOJI)
        .conditionExpression(MemeEmojiDdbConstants.CONDITION_EXISTS_ID_AND_STATUS_PENDING)
        .expressionAttributeNames(MemeEmojiDdbConstants.REJECT_EXPRESSION_ATTRIBUTE_NAMES)
        .expressionAttributeValues(expressionAttributeValues)
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    // 5) 거절 결과 반환
    UpdateItemResponse response = dynamoDbClient.updateItem(updateItemRequest);
    return MemeEmojiRecordMapper.toDomain(response.attributes());
  }
}