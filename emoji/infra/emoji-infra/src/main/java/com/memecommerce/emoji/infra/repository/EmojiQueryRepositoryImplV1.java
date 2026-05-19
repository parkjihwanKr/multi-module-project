package com.memecommerce.emoji.infra.repository;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiStatus;
import com.memecommerce.emoji.port.repository.EmojiQueryRepositoryV1;
import com.memecommerce.emoji.port.usecase.query.GetSummarizedEmojiQuery;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

@Deprecated
public class EmojiQueryRepositoryImplV1 implements EmojiQueryRepositoryV1 {

  private final DynamoDbTable<EmojiPack> emojiTable;
  private final DynamoDbIndex<EmojiPack> statusCreatedAtIndex;
  private final DynamoDbIndex<EmojiPack> ownerSubCreatedAtIndex;

  public EmojiQueryRepositoryImplV1(
      String emojiTableName, DynamoDbEnhancedClient enhancedClient) {
    this.emojiTable = enhancedClient.table(
        emojiTableName, TableSchema.fromImmutableClass(EmojiPack.class));
    this.statusCreatedAtIndex = emojiTable.index(EmojiPack.STATUS_CREATED_AT_INDEX);
    this.ownerSubCreatedAtIndex = emojiTable.index(EmojiPack.OWNER_SUB_CREATED_AT_INDEX);
  }

  @Override
  public Optional<EmojiPack> findById(String id) {
    // 1) PK 단건 조회
    return Optional.ofNullable(
        emojiTable.getItem(Key.builder().partitionValue(id).build())
    );
  }

  @Override
  public List<EmojiPack> findV1(GetSummarizedEmojiQuery query) {
    // 1) 인덱스 힌트에 따라 조회
    return switch (query.getIndex()) {
      case STATUS_CREATED_AT -> findByStatusCreatedAt(query);
      case OWNER_SUB_CREATED_AT -> findByOwnerSubCreatedAt(query);
    };
  }

  private List<EmojiPack> findByStatusCreatedAt(GetSummarizedEmojiQuery query) {
    // 1) status 기준 GSI 조회
    QueryEnhancedRequest.Builder builder = QueryEnhancedRequest.builder()
        .queryConditional(
            QueryConditional.keyEqualTo(
                Key.builder()
                    .partitionValue(query.getStatus().getCode())
                    .build()
            )
        )
        .scanIndexForward(query.isAsc())
        .limit(query.getSize());

    Map<String, AttributeValue> exclusiveStartKey = decodeCursor(query.getCursor());
    if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
      builder.exclusiveStartKey(exclusiveStartKey);
    }

    QueryEnhancedRequest request = builder.build();

    // 2) 삭제되지 않은 데이터만 반환
    return readItems(statusCreatedAtIndex, request, null);
  }

  private List<EmojiPack> findByOwnerSubCreatedAt(GetSummarizedEmojiQuery query) {
    // 1) ownerSub 기준 GSI 조회
    QueryEnhancedRequest.Builder builder = QueryEnhancedRequest.builder()
        .queryConditional(
            QueryConditional.keyEqualTo(
                Key.builder()
                    .partitionValue(query.getOwnerSub())
                    .build()
            )
        )
        .scanIndexForward(query.isAsc())
        .limit(query.getSize());

    Map<String, AttributeValue> exclusiveStartKey = decodeCursor(query.getCursor());
    if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
      builder.exclusiveStartKey(exclusiveStartKey);
    }

    QueryEnhancedRequest request = builder.build();

    // 2) mine=true + status 조합이면 status 후필터 적용
    return readItems(ownerSubCreatedAtIndex, request, query.getStatus());
  }

  private List<EmojiPack> readItems(
      DynamoDbIndex<EmojiPack> index, QueryEnhancedRequest request, EmojiStatus statusFilter) {
    List<EmojiPack> result = new ArrayList<>();

    for (Page<EmojiPack> page : index.query(request)) {
      for (EmojiPack emojiPack : page.items()) {
        // 1) null 제외
        if (emojiPack == null) continue;

        // 2) 소프트 딜리트 제외
        if (emojiPack.getIsDeleted()) continue;

        // 3) 상태 후필터 적용
        if (statusFilter != null && emojiPack.getStatus() != statusFilter) continue;
        result.add(emojiPack);

        // 4) 요청 size 만큼 채우면 즉시 종료
        if (result.size() >= request.limit()) return result;
      }
    }

    return result;
  }

  private Map<String, AttributeValue> decodeCursor(String cursor) {
    // 1) 현재는 커서 미사용 버전
    // 2) 다음 단계에서 base64/json -> exclusiveStartKey 복원 로직 추가
    return null;
  }
}