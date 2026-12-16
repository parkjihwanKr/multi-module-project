package com.memecommerce.meme.infra.repository;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.entity.MemeStatus;
import com.memecommerce.meme.domain.exception.MemeCustomException;
import com.memecommerce.meme.domain.exception.MemeExceptionCode;
import com.memecommerce.meme.infra.constants.MemeConstants;
import com.memecommerce.meme.infra.mapper.MemeRecordMapper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

@RequiredArgsConstructor
public final class MemeSnapshotDdbAdapterV1 {
  private static final int PAGE_SIZE = 100;

  private final DynamoDbClient dynamoDb;
  private final String tableName;

  public List<Meme> getActiveMemes() {
    List<Meme> memes = new ArrayList<>();
    Map<String, AttributeValue> cursor = Map.of();
    do {
      QueryResponse page = dynamoDb.query(activeMemesRequest(cursor));
      for (Map<String, AttributeValue> item : page.items()) {
        Meme meme = MemeRecordMapper.toMeme(item);
        if (meme.getStatus() == MemeStatus.ACTIVE && !meme.isDeleted()) {
          validateCatalogFields(meme);
          memes.add(meme);
        }
      }
      cursor = page.lastEvaluatedKey();
    } while (cursor != null && !cursor.isEmpty());

    // The ID tie-breaker keeps the order stable for identical update times.
    memes.sort(Comparator.comparing(Meme::getUpdatedAt).reversed().thenComparing(Meme::getId));
    return List.copyOf(memes);
  }

  private QueryRequest activeMemesRequest(Map<String, AttributeValue> cursor) {
    return QueryRequest.builder()
        .tableName(tableName)
        .indexName(MemeConstants.GSI_STATUS_UPDATED_AT)
        .keyConditionExpression("#status = :status")
        .expressionAttributeNames(Map.of("#status", MemeConstants.FIELD_STATUS))
        .expressionAttributeValues(Map.of(":status", AttributeValue.fromS(MemeStatus.ACTIVE.getCode())))
        .scanIndexForward(false)
        .limit(PAGE_SIZE)
        .exclusiveStartKey(cursor)
        .build();
  }

  private void validateCatalogFields(Meme meme) {
    if (meme.getId() == null || meme.getId().isBlank()
        || meme.getName() == null || meme.getName().isBlank()
        || meme.getDescription() == null || meme.getDescription().isBlank()
        || meme.getUpdatedAt() == null) {
      throw new MemeCustomException(MemeExceptionCode.INVALID_CATALOG_DATA);
    }
  }
}

