package com.memecommerce.memeemoji.infra.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants;
import com.memecommerce.memeemoji.infra.mapper.CreateMemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.repository.MemeEmojiAtomicRepositoryV1;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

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
}
