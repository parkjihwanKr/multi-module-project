package com.memecommerce.emoji.infra.repository;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.port.repository.EmojiQueryRepositoryV1;
import com.memecommerce.emoji.port.usecase.query.GetEmojiSummaryQuery;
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
    // 1) PK ?�건 조회
    return Optional.ofNullable(
        emojiTable.getItem(Key.builder().partitionValue(id).build())
    );
  }

  @Override
  public List<EmojiPack> findV1(GetEmojiSummaryQuery query) {
    // 1) ?�덱???�트???�라 조회
    return switch (query.getIndex()) {
      case STATUS_CREATED_AT -> findByStatusCreatedAt(query);
      case OWNER_SUB_CREATED_AT -> findByOwnerSubCreatedAt(query);
    };
  }

  private List<EmojiPack> findByStatusCreatedAt(GetEmojiSummaryQuery query) {
    // 1) status 기�? GSI 조회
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

    // 2) ??��?��? ?��? ?�이?�만 반환
    return readItems(statusCreatedAtIndex, request, null);
  }

  private List<EmojiPack> findByOwnerSubCreatedAt(GetEmojiSummaryQuery query) {
    // 1) ownerSub 기�? GSI 조회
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

    // 2) mine=true + status 조합?�면 status ?�필???�용
    return readItems(ownerSubCreatedAtIndex, request, query.getStatus());
  }

  private List<EmojiPack> readItems(
      DynamoDbIndex<EmojiPack> index, QueryEnhancedRequest request, EmojiPackStatus statusFilter) {
    List<EmojiPack> result = new ArrayList<>();

    for (Page<EmojiPack> page : index.query(request)) {
      for (EmojiPack emojiPack : page.items()) {
        // 1) null ?�외
        if (emojiPack == null) continue;

        // 2) ?�프???�리???�외
        if (emojiPack.getIsDeleted()) continue;

        // 3) ?�태 ?�필???�용
        if (statusFilter != null && emojiPack.getStatus() != statusFilter) continue;
        result.add(emojiPack);

        // 4) ?�청 size 만큼 채우�?즉시 종료
        if (result.size() >= request.limit()) return result;
      }
    }

    return result;
  }

  private Map<String, AttributeValue> decodeCursor(String cursor) {
    // 1) ?�재??커서 미사??버전
    // 2) ?�음 ?�계?�서 base64/json -> exclusiveStartKey 복원 로직 추�?
    return null;
  }
}