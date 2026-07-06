package com.memecommerce.post.infra.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.infra.ddb.schema.PostDdbConstants;
import com.memecommerce.post.infra.ddb.mapper.PostItemMapper;
import com.memecommerce.post.infra.ddb.support.PostRepositorySupport;
import com.memecommerce.post.infra.validator.PostValidator;
import com.memecommerce.post.port.repository.PostQueryRepositoryV1;
import com.memecommerce.post.port.usecase.query.GetSummarizedPostPageQuery;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class PostQueryRepositoryImplV1 implements PostQueryRepositoryV1{
  private static final String DEFAULT_STATUS = "PUBLISHED";
  private static final int DEFAULT_PUBLIC_LIST_SIZE = 15;
  private static final int FIXED_POST_LIMIT = 3;
  private static final int MIN_PAGE_SIZE = 1;
  private static final int MAX_PAGE_SIZE = 100;

  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final PostValidator validator;

  public PostQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, PostValidator validator){
    this.table = PostRepositorySupport.requireTable(table);
    this.dynamoDbClient = PostRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.validator = validator;
  }

  @Override
  public Optional<Post> findById(String id) {
    validator.validateGetById(id);

    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(PostRepositorySupport.pk(id))
                    .build())
            .item();

    if (item == null || item.isEmpty()) return Optional.empty();

    return Optional.of(PostItemMapper.toDomain(item));
  }

  @Override
  public List<Post> findPublicList() {
    Map<String, String> names = commonExpressionNames();
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PostDdbConstants.VALUE_STATUS, PostItemMapper.stringAttr(DEFAULT_STATUS));
    values.put(PostDdbConstants.VALUE_DELETED, PostItemMapper.boolAttr(false));
    values.put(
        PostDdbConstants.VALUE_ACCESS_LEVEL_PREFIX + "0",
        PostItemMapper.stringAttr(PostAccessLevel.PUBLIC.getCode()));

    QueryRequest request = QueryRequest.builder()
        .tableName(table)
        .indexName(PostDdbConstants.INDEX_STATUS_CREATED_AT)
        .keyConditionExpression(PostDdbConstants.KEY_CONDITION_STATUS)
        .filterExpression(
            PostDdbConstants.FILTER_NOT_DELETED
                + " AND "
                + publicAccessLevelFilter(PostDdbConstants.VALUE_ACCESS_LEVEL_PREFIX + "0"))
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .projectionExpression(summaryProjectionExpression())
        .scanIndexForward(false)
        .limit(DEFAULT_PUBLIC_LIST_SIZE)
        .build();

    return dynamoDbClient.query(request).items().stream()
        .map(PostItemMapper::toDomain)
        .toList();
  }

  @Override
  public PageResult<Post> findSummarizedPage(GetSummarizedPostPageQuery query) {
    validator.validateGetSummarizedPage(query);

    PageRequest pageRequest = query.getPageRequest();
    int size = pageRequest.clampSize(MIN_PAGE_SIZE, MAX_PAGE_SIZE);
    Map<String, AttributeValue> lastEvaluatedKey = CursorCodec.decode(pageRequest.getCursor());
    List<Post> fixedPosts = shouldShowFixedPosts(query, pageRequest)
        ? findFixedPosts(query)
        : List.of();
    Set<String> fixedIds = postIds(fixedPosts);
    int regularSize = Math.max(size - fixedPosts.size(), 0);

    List<Post> posts = new ArrayList<>(regularSize);
    if (regularSize > 0) {
      do {
        int remainingSize = regularSize - posts.size();
        QueryRequest request =
            query.isMine()
                ? buildMinePageRequest(query, remainingSize, lastEvaluatedKey)
                : buildPublishedPageRequest(query, remainingSize, lastEvaluatedKey);

        QueryResponse response = dynamoDbClient.query(request);
        response.items().stream()
            .map(PostItemMapper::toDomain)
            .filter(post -> post != null && !fixedIds.contains(post.getId()))
            .forEach(posts::add);

        lastEvaluatedKey = response.lastEvaluatedKey();
      } while (posts.size() < regularSize
          && lastEvaluatedKey != null
          && !lastEvaluatedKey.isEmpty());
    }

    String nextCursor = CursorCodec.encode(lastEvaluatedKey);

    return PageResult.of(
        mergeFixedPosts(fixedPosts, posts),
        nextCursor,
        nextCursor != null);
  }

  @Override
  public boolean existById(String id) {
    // 1) 아이디 조회 검증
    validator.validateGetById(id);

    // 2) 존재하는지 확인
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(PostRepositorySupport.pk(id))
                    .build())
            .item();

    // 3) boolean 타입 반환
    return item != null && !item.isEmpty();
  }

  private static boolean shouldShowFixedPosts(
      GetSummarizedPostPageQuery query, PageRequest pageRequest) {
    return query.canShowFixedPosts()
        && (pageRequest.getCursor() == null || pageRequest.getCursor().isBlank());
  }

  private List<Post> findFixedPosts(GetSummarizedPostPageQuery query) {
    Map<String, String> names = commonExpressionNames();
    Map<String, AttributeValue> values = new HashMap<>();
    String status = query.getStatus() == null ? DEFAULT_STATUS : query.getStatus();

    values.put(
        PostDdbConstants.VALUE_FIXED_INDEX_KEY,
        PostItemMapper.stringAttr(PostDdbConstants.FIXED_INDEX_KEY_VALUE));
    values.put(PostDdbConstants.VALUE_DELETED, PostItemMapper.boolAttr(false));
    values.put(
        PostDdbConstants.VALUE_FIXED_UNTIL,
        PostItemMapper.instantEpochMillisAttr(Instant.now()));

    List<String> filters = new ArrayList<>();
    filters.add(PostDdbConstants.FILTER_NOT_DELETED);
    filters.add(PostDdbConstants.NAME_STATUS + " = " + PostDdbConstants.VALUE_STATUS);
    values.put(PostDdbConstants.VALUE_STATUS, PostItemMapper.stringAttr(status));
    addAccessLevelFilter(query, values, filters);

    List<Post> fixedPosts = new ArrayList<>(FIXED_POST_LIMIT);
    Map<String, AttributeValue> lastEvaluatedKey = null;
    do {
      QueryRequest.Builder builder = QueryRequest.builder()
          .tableName(table)
          .indexName(PostDdbConstants.INDEX_FIXED_UNTIL)
          .keyConditionExpression(PostDdbConstants.KEY_CONDITION_FIXED_UNTIL)
          .filterExpression(String.join(" AND ", filters))
          .expressionAttributeNames(names)
          .expressionAttributeValues(values)
          .projectionExpression(summaryProjectionExpression())
          .scanIndexForward(false)
          .limit(FIXED_POST_LIMIT);

      if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
        builder.exclusiveStartKey(lastEvaluatedKey);
      }

      QueryResponse response = dynamoDbClient.query(builder.build());
      response.items().stream()
          .map(PostItemMapper::toDomain)
          .limit(FIXED_POST_LIMIT - fixedPosts.size())
          .forEach(fixedPosts::add);

      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (fixedPosts.size() < FIXED_POST_LIMIT
        && lastEvaluatedKey != null
        && !lastEvaluatedKey.isEmpty());

    return fixedPosts;
  }

  private static List<Post> mergeFixedPosts(List<Post> fixedPosts, List<Post> posts) {
    if (fixedPosts == null || fixedPosts.isEmpty()) {
      return posts;
    }

    List<Post> merged = new ArrayList<>(fixedPosts);
    Set<String> fixedIds = new HashSet<>();
    fixedPosts.stream()
        .map(Post::getId)
        .filter(id -> id != null && !id.isBlank())
        .forEach(fixedIds::add);

    if (posts != null) {
      posts.stream()
          .filter(post -> post != null && !fixedIds.contains(post.getId()))
          .forEach(merged::add);
    }
    return merged;
  }

  private static Set<String> postIds(List<Post> posts) {
    Set<String> ids = new HashSet<>();
    if (posts == null) {
      return ids;
    }

    posts.stream()
        .map(Post::getId)
        .filter(id -> id != null && !id.isBlank())
        .forEach(ids::add);
    return ids;
  }

  private QueryRequest buildMinePageRequest(
      GetSummarizedPostPageQuery query,
      int size,
      Map<String, AttributeValue> lastKey) {
    Map<String, String> names = commonExpressionNames();
    Map<String, AttributeValue> values = new HashMap<>();
    List<String> filters = new ArrayList<>();

    values.put(
        PostDdbConstants.VALUE_USER_SUB,
        PostItemMapper.stringAttr(query.getOwnerSub()));
    values.put(PostDdbConstants.VALUE_DELETED, PostItemMapper.boolAttr(false));
    filters.add(PostDdbConstants.FILTER_NOT_DELETED);
    if (!query.isMine()) {
      addAccessLevelFilter(query, values, filters);
    }

    QueryRequest.Builder builder = baseQueryBuilder(size, lastKey)
        .indexName(PostDdbConstants.INDEX_USER_SUB_CREATED_AT)
        .keyConditionExpression(PostDdbConstants.KEY_CONDITION_USER_SUB)
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .scanIndexForward(isAscending(query));

    if (query.getStatus() != null) {
      values.put(
          PostDdbConstants.VALUE_STATUS,
          PostItemMapper.stringAttr(query.getStatus()));
      filters.add(PostDdbConstants.NAME_STATUS + " = " + PostDdbConstants.VALUE_STATUS);
    }

    builder.filterExpression(String.join(" AND ", filters));
    return builder.build();
  }

  private QueryRequest buildPublishedPageRequest(
      GetSummarizedPostPageQuery query,
      int size,
      Map<String, AttributeValue> lastKey) {
    String status = query.getStatus() == null ? DEFAULT_STATUS : query.getStatus();

    Map<String, String> names = commonExpressionNames();
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PostDdbConstants.VALUE_STATUS, PostItemMapper.stringAttr(status));
    values.put(PostDdbConstants.VALUE_DELETED, PostItemMapper.boolAttr(false));
    List<String> filters = new ArrayList<>();
    filters.add(PostDdbConstants.FILTER_NOT_DELETED);
    addAccessLevelFilter(query, values, filters);

    return baseQueryBuilder(size, lastKey)
        .indexName(PostDdbConstants.INDEX_STATUS_CREATED_AT)
        .keyConditionExpression(PostDdbConstants.KEY_CONDITION_STATUS)
        .filterExpression(String.join(" AND ", filters))
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .scanIndexForward(isAscending(query))
        .build();
  }

  private QueryRequest.Builder baseQueryBuilder(
      int size, Map<String, AttributeValue> lastKey) {
    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .limit(size)
        .projectionExpression(summaryProjectionExpression());

    if (lastKey != null && !lastKey.isEmpty()) builder.exclusiveStartKey(lastKey);

    return builder;
  }

  private static boolean isAscending(GetSummarizedPostPageQuery query) {
    String sort = query.getSort();
    return sort != null && "OLDEST".equalsIgnoreCase(sort);
  }

  private static String summaryProjectionExpression() {
    return String.join(
        ", ",
        PostDdbConstants.NAME_ID,
        PostDdbConstants.NAME_USER_SUB,
        PostDdbConstants.NAME_TITLE,
        PostDdbConstants.NAME_TYPE,
        PostDdbConstants.NAME_STATUS,
        PostDdbConstants.NAME_ACCESS_LEVEL,
        PostDdbConstants.NAME_IMAGE_KEY_LIST,
        PostDdbConstants.NAME_REPRESENTATIVE_IMAGE_KEY,
        PostDdbConstants.NAME_COMMENT_COUNT,
        PostDdbConstants.NAME_REACTION_COUNT,
        PostDdbConstants.NAME_PINNED,
        PostDdbConstants.NAME_FIXED_UNTIL,
        PostDdbConstants.NAME_CREATED_AT,
        PostDdbConstants.NAME_UPDATED_AT);
  }

  private static Map<String, String> commonExpressionNames() {
    Map<String, String> names = new HashMap<>();
    names.put(PostDdbConstants.NAME_ID, PostDdbConstants.FIELD_ID);
    names.put(PostDdbConstants.NAME_USER_SUB, PostDdbConstants.FIELD_USER_SUB);
    names.put(PostDdbConstants.NAME_TITLE, PostDdbConstants.FIELD_TITLE);
    names.put(PostDdbConstants.NAME_TYPE, PostDdbConstants.FIELD_TYPE);
    names.put(PostDdbConstants.NAME_STATUS, PostDdbConstants.FIELD_STATUS);
    names.put(PostDdbConstants.NAME_ACCESS_LEVEL, PostDdbConstants.FIELD_ACCESS_LEVEL);
    names.put(PostDdbConstants.NAME_IMAGE_KEY_LIST, PostDdbConstants.FIELD_IMAGE_KEY_LIST);
    names.put(
        PostDdbConstants.NAME_REPRESENTATIVE_IMAGE_KEY,
        PostDdbConstants.FIELD_REPRESENTATIVE_IMAGE_KEY);
    names.put(PostDdbConstants.NAME_COMMENT_COUNT, PostDdbConstants.FIELD_COMMENT_COUNT);
    names.put(PostDdbConstants.NAME_REACTION_COUNT, PostDdbConstants.FIELD_REACTION_COUNT);
    names.put(PostDdbConstants.NAME_PINNED, PostDdbConstants.FIELD_PINNED);
    names.put(PostDdbConstants.NAME_FIXED_INDEX_KEY, PostDdbConstants.FIELD_FIXED_INDEX_KEY);
    names.put(PostDdbConstants.NAME_FIXED_UNTIL, PostDdbConstants.FIELD_FIXED_UNTIL);
    names.put(PostDdbConstants.NAME_DELETED, PostDdbConstants.FIELD_DELETED);
    names.put(PostDdbConstants.NAME_CREATED_AT, PostDdbConstants.FIELD_CREATED_AT);
    names.put(PostDdbConstants.NAME_UPDATED_AT, PostDdbConstants.FIELD_UPDATED_AT);
    return names;
  }

  private static void addAccessLevelFilter(
      GetSummarizedPostPageQuery query,
      Map<String, AttributeValue> values,
      List<String> filters) {
    List<PostAccessLevel> visibleAccessLevels = query.getVisibleAccessLevels();
    if (visibleAccessLevels == null || visibleAccessLevels.isEmpty()) {
      visibleAccessLevels = List.of(PostAccessLevel.PUBLIC);
    }

    List<String> placeholders = new ArrayList<>();
    for (int i = 0; i < visibleAccessLevels.size(); i++) {
      String placeholder = PostDdbConstants.VALUE_ACCESS_LEVEL_PREFIX + i;
      placeholders.add(placeholder);
      values.put(placeholder, PostItemMapper.stringAttr(visibleAccessLevels.get(i).getCode()));
    }

    filters.add(
        "("
            + PostDdbConstants.NAME_ACCESS_LEVEL
            + " IN ("
            + String.join(", ", placeholders)
            + ") OR attribute_not_exists("
            + PostDdbConstants.NAME_ACCESS_LEVEL
            + "))");
  }

  private static String publicAccessLevelFilter(String placeholder) {
    return "("
        + PostDdbConstants.NAME_ACCESS_LEVEL
        + " = "
        + placeholder
        + " OR attribute_not_exists("
        + PostDdbConstants.NAME_ACCESS_LEVEL
        + "))";
  }
}
