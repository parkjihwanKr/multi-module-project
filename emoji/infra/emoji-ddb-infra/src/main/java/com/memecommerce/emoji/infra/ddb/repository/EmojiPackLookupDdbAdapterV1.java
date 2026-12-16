package com.memecommerce.emoji.infra.ddb.repository;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.ddb.mapper.EmojiItemMapper;
import com.memecommerce.emoji.infra.ddb.schema.EmojiDdbSchema;
import com.memecommerce.emoji.infra.ddb.support.EmojiRepositorySupport;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;

public final class EmojiPackLookupDdbAdapterV1 {
  private final String emojiTable;
  private final DynamoDbClient dynamoDbClient;

  public EmojiPackLookupDdbAdapterV1(String emojiTable, DynamoDbClient dynamoDbClient) {
    this.emojiTable = EmojiRepositorySupport.requireTable(emojiTable);
    this.dynamoDbClient = EmojiRepositorySupport.requireDynamoDbClient(dynamoDbClient);
  }

  public Optional<EmojiPack> findById(String id) {
    // 1) 단건 조회 대상 ID 검증
    if (id == null || id.isBlank()) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, EmojiDdbSchema.FIELD_ID);
    }

    // 2) DynamoDB 단건 조회 Key 생성
    Map<String, AttributeValue> key = Map.of(
        EmojiDdbSchema.FIELD_ID, AttributeValue.builder().s(id).build());

    GetItemResponse response;
    try {
      // 3) PK 기반으로 이모지 팩 단건 조회
      response = dynamoDbClient.getItem(
          GetItemRequest.builder()
              .tableName(emojiTable)
              .key(key)
              .build());
    } catch (DynamoDbException ddbException) {
      // 4) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }

    // 5) 조회 결과가 없으면 Optional.empty 반환
    if (response.item() == null || response.item().isEmpty()) {
      return Optional.empty();
    }

    // 6) 조회된 Item을 도메인 객체로 변환
    return Optional.of(EmojiItemMapper.toDomain(response.item()));
  }
}
