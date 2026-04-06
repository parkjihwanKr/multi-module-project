package com.memecommerce.meme.infra.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.infra.validator.MemeValidator;
import com.memecommerce.meme.port.repository.MemeQueryRepositoryV1;
import com.memecommerce.meme.port.usecase.query.GetMemeListQuery;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

@RequiredArgsConstructor
public class MemeQueryRepositoryImplV1 implements MemeQueryRepositoryV1 {

  private final DynamoDbTable<Meme> memeTable;
  private final ObjectMapper objectMapper;
  private final MemeValidator memeValidator;

  @Override
  public Optional<Meme> findById(String id) {
    // 1) ID 검증
    memeValidator.validateId(id);

    // 2) Key 생성 및 반환
    Key key = Key.builder().partitionValue(id).build();
    return Optional.ofNullable(memeTable.getItem(key));
  }

  @Override
  public PageResult<Meme> findList(GetMemeListQuery query) {
    PageRequest pageRequest = query.getPageRequest();
    int size = pageRequest.clampSize(1, 100);

    boolean scanIndexForward =
        switch (query.getOrder()) {
          case LATEST -> false;
          case OLDEST -> true;
        };

    DynamoDbIndex<Meme> statusUpdatedAtIndex = memeTable.index(Meme.GSI_STATUS_UPDATED_AT);

    QueryEnhancedRequest.Builder requestBuilder =
        QueryEnhancedRequest.builder()
            .queryConditional(
                QueryConditional.keyEqualTo(
                    Key.builder()
                        .partitionValue(query.getStatus())
                        .build()))
            .scanIndexForward(scanIndexForward)
            .limit(size);

    Map<String, AttributeValue> exclusiveStartKey = decodeCursor(pageRequest.getCursor());
    if (!exclusiveStartKey.isEmpty()) {
      requestBuilder.exclusiveStartKey(exclusiveStartKey);
    }

    Page<Meme> page =
        statusUpdatedAtIndex.query(requestBuilder.build())
            .stream()
            .findFirst()
            .orElseGet(() -> Page.create(List.of(), null));

    List<Meme> memes = page.items().stream().collect(Collectors.toList());

    String nextCursor =
        page.lastEvaluatedKey() != null && !page.lastEvaluatedKey().isEmpty()
            ? encodeCursor(page.lastEvaluatedKey())
            : null;

    return PageResult.of(memes, nextCursor);
  }

  private String encodeCursor(Map<String, AttributeValue> lastEvaluatedKey) {
    try {
      String json = objectMapper.writeValueAsString(lastEvaluatedKey);
      return Base64.getUrlEncoder()
          .withoutPadding()
          .encodeToString(json.getBytes(StandardCharsets.UTF_8));
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("Failed to encode cursor", e);
    }
  }

  private Map<String, AttributeValue> decodeCursor(String cursor) {
    if (cursor == null || cursor.isBlank()) {
      return Map.of();
    }

    try {
      byte[] decoded = Base64.getUrlDecoder().decode(cursor);
      String json = new String(decoded, StandardCharsets.UTF_8);
      return objectMapper.readValue(
          json,
          new TypeReference<Map<String, AttributeValue>>() {});
    } catch (Exception e) {
      throw new IllegalArgumentException("Invalid cursor", e);
    }
  }
}