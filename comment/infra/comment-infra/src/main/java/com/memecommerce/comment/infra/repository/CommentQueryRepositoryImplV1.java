package com.memecommerce.comment.infra.repository;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.infra.constant.CommentDdbConstants;
import com.memecommerce.comment.infra.mapper.CommentItemMapper;
import com.memecommerce.comment.infra.validator.CommentValidator;
import com.memecommerce.comment.port.repository.CommentQueryRepositoryV1;
import com.memecommerce.comment.port.usecase.query.GetCommentPageQuery;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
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

public class CommentQueryRepositoryImplV1 implements CommentQueryRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final CommentValidator validator;

  public CommentQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, CommentValidator validator){
    this.dynamoDbClient = CommentRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = CommentRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  @Override
  public PageResult<Comment> findPageByPostId(GetCommentPageQuery query) {
    validator.validateGetCommentPage(query);

    PageRequest pageRequest = query.getPageRequest();
    int size = pageRequest.clampSize(
        PageRequestDefaults.MIN_SIZE,
        PageRequestDefaults.MAX_SIZE);
    Map<String, AttributeValue> lastEvaluatedKey = CursorCodec.decode(pageRequest.getCursor());
    List<Comment> comments = new ArrayList<>(size);

    do {
      QueryResponse response = dynamoDbClient.query(
          buildPostCommentPageRequest(query, size - comments.size(), lastEvaluatedKey));

      response.items().stream()
          .map(CommentItemMapper::toDomain)
          .forEach(comments::add);

      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (comments.size() < size
        && lastEvaluatedKey != null
        && !lastEvaluatedKey.isEmpty());

    String nextCursor = CursorCodec.encode(lastEvaluatedKey);
    return PageResult.of(comments, nextCursor, nextCursor != null);
  }

  @Override
  public Optional<Comment> findById(String id) {
    // 1) 아이디 검증
    validator.validateId(id);

    // 2) 댓글 조회 요청
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(CommentRepositorySupport.pk(id))
                    .build())
            .item();

    // 3) item 확인
    if (item == null || item.isEmpty()) return Optional.empty();

    // 4) 최종 응답
    return Optional.of(CommentItemMapper.toDomain(item));
  }

  private QueryRequest buildPostCommentPageRequest(
      GetCommentPageQuery query,
      int size,
      Map<String, AttributeValue> lastEvaluatedKey) {
    Map<String, String> names = commonExpressionNames();
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(CommentDdbConstants.VALUE_POST_ID, CommentItemMapper.stringAttr(query.getPostId()));

    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .indexName(CommentDdbConstants.INDEX_POST_ID_CREATED_AT)
        .keyConditionExpression(CommentDdbConstants.KEY_CONDITION_POST_ID)
        .filterExpression(CommentDdbConstants.FILTER_TOP_LEVEL_COMMENT)
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .projectionExpression(projectionExpression())
        .scanIndexForward(true)
        .limit(size);

    if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
      builder.exclusiveStartKey(lastEvaluatedKey);
    }

    return builder.build();
  }

  private static Map<String, String> commonExpressionNames() {
    Map<String, String> names = new HashMap<>();
    names.put(CommentDdbConstants.NAME_ID, CommentDdbConstants.FIELD_ID);
    names.put(CommentDdbConstants.NAME_POST_ID, CommentDdbConstants.FIELD_POST_ID);
    names.put(
        CommentDdbConstants.NAME_PARENT_COMMENT_ID,
        CommentDdbConstants.FIELD_PARENT_COMMENT_ID);
    names.put(CommentDdbConstants.NAME_ROOT_COMMENT_ID, CommentDdbConstants.FIELD_ROOT_COMMENT_ID);
    names.put(CommentDdbConstants.NAME_USER_SUB, CommentDdbConstants.FIELD_USER_SUB);
    names.put(CommentDdbConstants.NAME_CONTENT, CommentDdbConstants.FIELD_CONTENT);
    names.put(CommentDdbConstants.NAME_REPLY_COUNT, CommentDdbConstants.FIELD_REPLY_COUNT);
    names.put(CommentDdbConstants.NAME_CREATED_AT, CommentDdbConstants.FIELD_CREATED_AT);
    names.put(CommentDdbConstants.NAME_UPDATED_AT, CommentDdbConstants.FIELD_UPDATED_AT);
    names.put(CommentDdbConstants.NAME_VER, CommentDdbConstants.FIELD_VER);
    return names;
  }

  private static String projectionExpression() {
    return String.join(
        ", ",
        CommentDdbConstants.NAME_ID,
        CommentDdbConstants.NAME_POST_ID,
        CommentDdbConstants.NAME_PARENT_COMMENT_ID,
        CommentDdbConstants.NAME_ROOT_COMMENT_ID,
        CommentDdbConstants.NAME_USER_SUB,
        CommentDdbConstants.NAME_CONTENT,
        CommentDdbConstants.NAME_REPLY_COUNT,
        CommentDdbConstants.NAME_CREATED_AT,
        CommentDdbConstants.NAME_UPDATED_AT,
        CommentDdbConstants.NAME_VER);
  }
}
