package com.memecommerce.post.infra.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.infra.constant.PostDdbConstants;
import com.memecommerce.post.infra.mapper.PostItemMapper;
import com.memecommerce.post.infra.validator.PostValidator;
import com.memecommerce.post.port.repository.PostQueryRepositoryV1;
import com.memecommerce.post.port.usecase.query.GetSummarizedPostPageQuery;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class PostQueryRepositoryImplV1 implements PostQueryRepositoryV1{
  private static final String DEFAULT_STATUS = "PUBLISHED";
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
  public Optional<Post> getById(String id) {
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
  public PageResult<Post> findSummarizedPage(GetSummarizedPostPageQuery query) {
    validator.validateGetSummarizedPage(query);

    PageRequest pageRequest = query.getPageRequest();
    int size = pageRequest.clampSize(MIN_PAGE_SIZE, MAX_PAGE_SIZE);
    Map<String, AttributeValue> lastEvaluatedKey = CursorCodec.decode(pageRequest.getCursor());

    List<Post> posts = new ArrayList<>(size);
    do {
      QueryRequest request =
          query.isMine()
              ? buildMinePageRequest(query, size, lastEvaluatedKey)
              : buildPublishedPageRequest(query, size, lastEvaluatedKey);

      QueryResponse response = dynamoDbClient.query(request);
      response.items().stream()
          .map(PostItemMapper::toDomain)
          .forEach(posts::add);

      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (posts.size() < size
        && lastEvaluatedKey != null
        && !lastEvaluatedKey.isEmpty());

    String nextCursor = posts.size() >= size ? CursorCodec.encode(lastEvaluatedKey) : null;

    return PageResult.of(
        posts.stream().limit(size).toList(),
        nextCursor,
        nextCursor != null);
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

    return baseQueryBuilder(size, lastKey)
        .indexName(PostDdbConstants.INDEX_STATUS_CREATED_AT)
        .keyConditionExpression(PostDdbConstants.KEY_CONDITION_STATUS)
        .filterExpression(PostDdbConstants.FILTER_NOT_DELETED)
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
        PostDdbConstants.NAME_IMAGE_KEY_LIST,
        PostDdbConstants.NAME_COMMENT_COUNT,
        PostDdbConstants.NAME_REACTION_COUNT,
        PostDdbConstants.NAME_PINNED,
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
    names.put(PostDdbConstants.NAME_IMAGE_KEY_LIST, PostDdbConstants.FIELD_IMAGE_KEY_LIST);
    names.put(PostDdbConstants.NAME_COMMENT_COUNT, PostDdbConstants.FIELD_COMMENT_COUNT);
    names.put(PostDdbConstants.NAME_REACTION_COUNT, PostDdbConstants.FIELD_REACTION_COUNT);
    names.put(PostDdbConstants.NAME_PINNED, PostDdbConstants.FIELD_PINNED);
    names.put(PostDdbConstants.NAME_DELETED, PostDdbConstants.FIELD_DELETED);
    names.put(PostDdbConstants.NAME_CREATED_AT, PostDdbConstants.FIELD_CREATED_AT);
    names.put(PostDdbConstants.NAME_UPDATED_AT, PostDdbConstants.FIELD_UPDATED_AT);
    return names;
  }
}
