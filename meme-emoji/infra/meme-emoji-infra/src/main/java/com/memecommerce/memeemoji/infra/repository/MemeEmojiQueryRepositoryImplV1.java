package com.memecommerce.memeemoji.infra.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiRecordMapper;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.repository.MemeEmojiQueryRepositoryV1;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;

@RequiredArgsConstructor
public class MemeEmojiQueryRepositoryImplV1 implements MemeEmojiQueryRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final ObjectMapper objectMapper;
  private final MemeEmojiValidator validator;

  @Override
  public Optional<MemeEmoji> findById(String id){
    // 1) ID 검증
    validator.validateId(id);

    // 2) PK Key 생성
    Map<String, AttributeValue> key =
        Map.of(MemeEmojiDdbConstants.FIELD_ID, AttributeValue.builder().s(id).build());

    // 3) 단건 조회
    GetItemRequest request =
        GetItemRequest.builder()
            .tableName(table)
            .key(key)
            .build();

    GetItemResponse response = dynamoDbClient.getItem(request);
    if (!response.hasItem() || response.item().isEmpty()) {
      return Optional.empty();
    }

    // 4) Meme 변환 후 반환
    return Optional.of(MemeEmojiRecordMapper.toDomain(response.item()));
  }
}
