package com.memecommerce.reaction.infra.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.infra.constants.ReactionDdbConstants;
import com.memecommerce.reaction.infra.mapper.ReactionItemMapper;
import com.memecommerce.reaction.infra.validator.ReactionValidator;
import com.memecommerce.reaction.port.usecase.query.GetCommentReactionSummaryListQuery;
import com.memecommerce.reaction.port.usecase.query.GetPostReactionSummaryListQuery;
import com.memecommerce.reaction.port.usecase.result.GetCommentReactionSummaryResult;
import com.memecommerce.reaction.port.usecase.result.GetPostReactionSummaryResult;
import com.memecommerce.reaction.port.usecase.result.ReactionSummaryResult;
import com.memecommerce.reaction.port.respository.ReactionQueryRepositoryV1;
import com.memecommerce.reaction.port.usecase.query.GetReactionSummaryPageQuery;
import com.memecommerce.reaction.port.usecase.sort.ReactionPageSort;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class ReactionQueryRepositoryImplV1 implements ReactionQueryRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final ReactionValidator validator;

  public ReactionQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, ReactionValidator validator) {
    this.dynamoDbClient = ReactionRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = ReactionRepositorySupport.requireTable(table);
    this.validator = Objects.requireNonNull(validator);
  }

  @Override
  public Optional<Reaction> findByTargetUserEmoji(
      ReactionTargetType targetType,
      String targetId,
      String userSub,
      ReactionEmojiType emojiType,
      String reactionEmojiId) {
    validator.existsByTargetUserEmoji(targetType, targetId, userSub, emojiType, reactionEmojiId);
    String reactionKey =
        Reaction.buildReactionKey(targetType, targetId, userSub, emojiType, reactionEmojiId);

    QueryRequest request = QueryRequest.builder()
        .tableName(table)
        .indexName(ReactionDdbConstants.REACTION_KEY_INDEX)
        .keyConditionExpression(ReactionDdbConstants.REACTION_KEY_CONDITION)
        .expressionAttributeNames(Map.of(
            ReactionDdbConstants.NAME_REACTION_KEY, ReactionDdbConstants.FIELD_REACTION_KEY))
        .expressionAttributeValues(Map.of(
            ReactionDdbConstants.VALUE_REACTION_KEY, AttributeValue.fromS(reactionKey)))
        .limit(1)
        .build();

    QueryResponse response = dynamoDbClient.query(request);
    if (response.items().isEmpty()) {
      return Optional.empty();
    }
    return Optional.ofNullable(ReactionItemMapper.toDomain(response.items().get(0)));
  }

  @Override
  public boolean existsByTargetUserEmoji(
      ReactionTargetType targetType,
      String targetId,
      String userSub,
      ReactionEmojiType emojiType,
      String reactionEmojiId) {
    return findByTargetUserEmoji(targetType, targetId, userSub, emojiType, reactionEmojiId)
        .isPresent();
  }

  @Override
  public Optional<Reaction> findById(String id) {
    validator.validateId(id);

    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(ReactionRepositorySupport.pk(id))
                    .consistentRead(true)
                    .build())
            .item();

    if (item == null || item.isEmpty()) return Optional.empty();

    return Optional.of(ReactionItemMapper.toDomain(item));
  }

  @Override
  public List<Reaction> findByTarget(ReactionTargetType targetType, String targetId) {
    validator.validateTarget(targetType, targetId);

    List<Reaction> reactions = new ArrayList<>();
    Map<String, AttributeValue> lastEvaluatedKey = Map.of();

    do {
      QueryResponse response =
          dynamoDbClient.query(findByTargetQueryRequest(targetType, targetId, lastEvaluatedKey));

      response.items().stream()
          .map(ReactionItemMapper::toDomain)
          .filter(Objects::nonNull)
          .forEach(reactions::add);

      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());

    return reactions;
  }

  @Override
  public PageResult<ReactionSummaryResult.EmojiCount> getSummaryPage(
      GetReactionSummaryPageQuery query) {
    validator.validateGetSummaryPage(query);

    Map<String, EmojiAggregate> aggregates = new HashMap<>();
    Map<String, AttributeValue> lastEvaluatedKey = Map.of();

    do {
      QueryResponse response = dynamoDbClient.query(summaryQueryRequest(query, lastEvaluatedKey));
      response.items().stream()
          .map(ReactionItemMapper::toDomain)
          .filter(Objects::nonNull)
          .filter(reaction -> query.getEmojiType().equals(reaction.getEmojiType()))
          .forEach(reaction -> addReaction(aggregates, reaction, query.getViewerSub()));

      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());

    List<ReactionSummaryResult.EmojiCount> sorted =
        aggregates.values().stream()
            .sorted(comparator(query.getSort()))
            .map(EmojiAggregate::toEmojiCount)
            .toList();

    int size = query.getPageRequest().clampSize(1, 100);
    int offset = parseOffset(query.getPageRequest().getCursor());
    int from = Math.min(offset, sorted.size());
    int to = Math.min(from + size, sorted.size());
    String nextCursor = to < sorted.size() ? Integer.toString(to) : null;

    return PageResult.of(new ArrayList<>(sorted.subList(from, to)), nextCursor, nextCursor != null);
  }

  @Override
  public List<GetPostReactionSummaryResult> getTop10PostSummaryList(
      GetPostReactionSummaryListQuery query) {
    // 1) 검증
    validator.validateGetPostSummaryPage(query);

    // 2) Post target 기준 리액션 집계
    Map<String, EmojiAggregate> aggregates = new HashMap<>();
    Map<String, AttributeValue> lastEvaluatedKey = Map.of();

    do {
      QueryResponse response = dynamoDbClient.query(
          postSummaryQueryRequest(query, lastEvaluatedKey));

      response.items().stream()
          .map(ReactionItemMapper::toDomain)
          .filter(Objects::nonNull)
          .forEach(reaction -> addReaction(aggregates, reaction, null));

      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());

    // 3) 정렬 기준에 따라 상위 N개 리액션 추출
    return aggregates.values().stream()
        .sorted(comparator(query.getSort()))
        .limit(query.getLimit())
        .map(this::toPostReactionSummaryResult)
        .toList();
  }

  @Override
  public List<GetCommentReactionSummaryResult> getCommentSummaryPage(
      GetCommentReactionSummaryListQuery query) {
    validator.validateGetCommentSummaryPage(query);
    return null;
  }

  private QueryRequest summaryQueryRequest(
      GetReactionSummaryPageQuery query, Map<String, AttributeValue> lastEvaluatedKey) {
    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .indexName(ReactionDdbConstants.TARGET_CREATED_AT_INDEX)
        .keyConditionExpression(ReactionDdbConstants.NAME_TARGET_KEY
            + " = " + ReactionDdbConstants.VALUE_TARGET_KEY)
        .filterExpression(ReactionDdbConstants.NAME_EMOJI_TYPE
            + " = " + ReactionDdbConstants.VALUE_EMOJI_TYPE)
        .expressionAttributeNames(
            Map.of(
                ReactionDdbConstants.NAME_TARGET_KEY, ReactionDdbConstants.FIELD_TARGET_KEY,
                ReactionDdbConstants.NAME_EMOJI_TYPE, ReactionDdbConstants.FIELD_EMOJI_TYPE))
        .expressionAttributeValues(
            Map.of(
                ReactionDdbConstants.VALUE_TARGET_KEY,
                AttributeValue.fromS(
                    Reaction.buildTargetKey(query.getTargetType(), query.getTargetId())),
                ReactionDdbConstants.VALUE_EMOJI_TYPE,
                AttributeValue.fromS(query.getEmojiType().getCode())));

    if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
      builder.exclusiveStartKey(lastEvaluatedKey);
    }

    return builder.build();
  }

  private QueryRequest findByTargetQueryRequest(
      ReactionTargetType targetType,
      String targetId,
      Map<String, AttributeValue> lastEvaluatedKey) {
    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .indexName(ReactionDdbConstants.TARGET_CREATED_AT_INDEX)
        .keyConditionExpression(ReactionDdbConstants.NAME_TARGET_KEY
            + " = " + ReactionDdbConstants.VALUE_TARGET_KEY)
        .expressionAttributeNames(
            Map.of(
                ReactionDdbConstants.NAME_TARGET_KEY, ReactionDdbConstants.FIELD_TARGET_KEY))
        .expressionAttributeValues(
            Map.of(
                ReactionDdbConstants.VALUE_TARGET_KEY,
                AttributeValue.fromS(Reaction.buildTargetKey(targetType, targetId))));

    if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
      builder.exclusiveStartKey(lastEvaluatedKey);
    }

    return builder.build();
  }

  private void addReaction(Map<String, EmojiAggregate> aggregates, Reaction reaction, String viewerSub) {
    aggregates
        .computeIfAbsent(
            reaction.getReactionEmojiId(),
            reactionEmojiId -> new EmojiAggregate(
                reaction.getEmojiType().getCode(),
                reactionEmojiId))
        .add(reaction.getCreatedAt(), viewerSub != null && viewerSub.equals(reaction.getUserSub()) ? reaction.getId() : null);
  }

  private Comparator<EmojiAggregate> comparator(ReactionPageSort sort) {
    return switch (sort) {
      case LATEST -> Comparator
          .comparing(EmojiAggregate::latestAt, Comparator.nullsLast(Comparator.naturalOrder()))
          .reversed();
      case OLDEST -> Comparator
          .comparing(EmojiAggregate::oldestAt, Comparator.nullsLast(Comparator.naturalOrder()));
      case LEAST_USED -> Comparator
          .comparingLong(EmojiAggregate::count)
          .thenComparing(EmojiAggregate::reactionEmojiId);
      case MOST_USED -> Comparator
          .comparingLong(EmojiAggregate::count)
          .reversed()
          .thenComparing(EmojiAggregate::reactionEmojiId);
    };
  }

  private int parseOffset(String cursor) {
    if (cursor == null || cursor.isBlank()) {
      return 0;
    }

    try {
      return Math.max(0, Integer.parseInt(cursor));
    } catch (NumberFormatException ignored) {
      return 0;
    }
  }

  private QueryRequest postSummaryQueryRequest(
      GetPostReactionSummaryListQuery query,
      Map<String, AttributeValue> lastEvaluatedKey) {

    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .indexName(ReactionDdbConstants.TARGET_CREATED_AT_INDEX)
        .keyConditionExpression(ReactionDdbConstants.NAME_TARGET_KEY
            + " = " + ReactionDdbConstants.VALUE_TARGET_KEY)
        .expressionAttributeNames(
            Map.of(
                ReactionDdbConstants.NAME_TARGET_KEY,
                ReactionDdbConstants.FIELD_TARGET_KEY))
        .expressionAttributeValues(
            Map.of(
                ReactionDdbConstants.VALUE_TARGET_KEY,
                AttributeValue.fromS(
                    Reaction.buildTargetKey(
                        ReactionTargetType.POST,
                        query.getPostId()))));

    // 1) 커서가 존재하면 이전 조회 지점 이후부터 조회
    if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
      builder.exclusiveStartKey(lastEvaluatedKey);
    }

    // 2) 최종 QueryRequest 반환
    return builder.build();
  }

  private GetPostReactionSummaryResult toPostReactionSummaryResult(
      EmojiAggregate aggregate) {
    return GetPostReactionSummaryResult.builder()
        .emojiType(aggregate.getEmojiType())
        .reactionEmojiId(aggregate.reactionEmojiId())
        .count(aggregate.count())
        .build();
  }
}
