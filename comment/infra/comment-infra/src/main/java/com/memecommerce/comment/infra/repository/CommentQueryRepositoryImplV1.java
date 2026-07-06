package com.memecommerce.comment.infra.repository;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.infra.ddb.constants.CommentDdbExpressions;
import com.memecommerce.comment.infra.ddb.constants.CommentDdbTokens;
import com.memecommerce.comment.infra.ddb.mapper.CommentItemMapper;
import com.memecommerce.comment.infra.ddb.schema.CommentDdbSchema;
import com.memecommerce.comment.infra.ddb.support.CommentRepositorySupport;
import com.memecommerce.comment.infra.validator.CommentValidator;
import com.memecommerce.comment.port.repository.CommentQueryRepositoryV1;
import com.memecommerce.comment.port.usecase.query.GetCommentPageQuery;
import com.memecommerce.comment.port.usecase.query.GetReplyPageQuery;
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
      DynamoDbClient dynamoDbClient, String table, CommentValidator validator) {
    // 1) DynamoDB Client와 테이블명 검증
    this.dynamoDbClient = CommentRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = CommentRepositorySupport.requireTable(table);

    // 2) 댓글 조회 Repository 검증기 주입
    this.validator = validator;
  }

  @Override
  public PageResult<Comment> findPageByPostId(GetCommentPageQuery query) {
    // 1) 댓글 페이지 조회 Query 검증
    validator.validateGetCommentPage(query);

    // 2) 페이지 요청값 추출
    PageRequest pageRequest = query.getPageRequest();

    // 3) 허용 범위 안에서 페이지 크기 보정
    int size = pageRequest.clampSize(
        PageRequestDefaults.MIN_SIZE,
        PageRequestDefaults.MAX_SIZE);

    // 4) 커서 기반 LastEvaluatedKey 복원
    Map<String, AttributeValue> lastEvaluatedKey = CursorCodec.decode(pageRequest.getCursor());

    // 5) 최종 반환할 댓글 목록 초기화
    List<Comment> comments = new ArrayList<>(size);

    // 6) 필터링 결과 기준으로 요청한 개수만큼 채울 때까지 반복 조회
    do {
      QueryResponse response = dynamoDbClient.query(
          buildPostCommentPageRequest(query, size - comments.size(), lastEvaluatedKey));

      // 7) DynamoDB item을 Comment 도메인 객체로 변환
      response.items().stream()
          .map(CommentItemMapper::toDomain)
          .forEach(comments::add);

      // 8) 다음 페이지 조회를 위한 LastEvaluatedKey 갱신
      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (comments.size() < size
        && lastEvaluatedKey != null
        && !lastEvaluatedKey.isEmpty());

    // 9) 다음 커서 생성 후 PageResult 반환
    String nextCursor = CursorCodec.encode(lastEvaluatedKey);
    return PageResult.of(comments, nextCursor, nextCursor != null);
  }

  @Override
  public Optional<Comment> findById(String id) {
    // 1) 댓글 아이디 검증
    validator.validateId(id);

    // 2) PK 기준 단건 조회
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(CommentRepositorySupport.pk(id))
                    .build())
            .item();

    // 3) 조회 결과가 없으면 Optional.empty 반환
    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    // 4) DynamoDB item을 Comment 도메인 객체로 변환
    return Optional.of(CommentItemMapper.toDomain(item));
  }

  @Override
  public PageResult<Comment> findReplyPageByCommentId(GetReplyPageQuery query) {
    // 1) 답글 페이지 조회 Query 검증
    validator.validateGetReplyPage(query);

    // 2) 페이지 요청값 추출
    PageRequest pageRequest = query.getPageRequest();

    // 3) 허용 범위 안에서 페이지 크기 보정
    int size = pageRequest.clampSize(
        PageRequestDefaults.MIN_SIZE,
        PageRequestDefaults.MAX_SIZE);

    // 4) 커서 기반 LastEvaluatedKey 복원
    Map<String, AttributeValue> lastEvaluatedKey = CursorCodec.decode(pageRequest.getCursor());

    // 5) 최종 반환할 답글 목록 초기화
    List<Comment> replies = new ArrayList<>(size);

    // 6) 요청한 개수만큼 채울 때까지 답글 페이지 반복 조회
    do {
      QueryResponse response = dynamoDbClient.query(
          buildReplyPageRequest(query, size - replies.size(), lastEvaluatedKey));

      // 7) DynamoDB item을 Comment 도메인 객체로 변환
      response.items().stream()
          .map(CommentItemMapper::toDomain)
          .forEach(replies::add);

      // 8) 다음 페이지 조회를 위한 LastEvaluatedKey 갱신
      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (replies.size() < size
        && lastEvaluatedKey != null
        && !lastEvaluatedKey.isEmpty());

    // 9) 다음 커서 생성 후 PageResult 반환
    String nextCursor = CursorCodec.encode(lastEvaluatedKey);
    return PageResult.of(replies, nextCursor, nextCursor != null);
  }

  private QueryRequest buildPostCommentPageRequest(
      GetCommentPageQuery query,
      int size,
      Map<String, AttributeValue> lastEvaluatedKey) {
    // 1) Projection/Filter에 사용할 attribute name 구성
    Map<String, String> names = commonExpressionNames();

    // 2) 게시글 아이디 조건값 구성
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(CommentDdbTokens.VALUE_POST_ID, CommentItemMapper.stringAttr(query.getPostId()));

    // 3) 게시글 기준 댓글 페이지 조회 QueryRequest 생성
    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .indexName(CommentDdbSchema.INDEX_POST_ID_CREATED_AT)
        .keyConditionExpression(CommentDdbExpressions.keyConditionPostId())
        .filterExpression(CommentDdbExpressions.filterTopLevelComment())
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .projectionExpression(projectionExpression())
        .scanIndexForward(true)
        .limit(size);

    // 4) 커서가 존재하면 이전 조회 지점 이후부터 조회
    if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
      builder.exclusiveStartKey(lastEvaluatedKey);
    }

    // 5) 최종 QueryRequest 반환
    return builder.build();
  }

  private QueryRequest buildReplyPageRequest(
      GetReplyPageQuery query,
      int size,
      Map<String, AttributeValue> lastEvaluatedKey) {
    // 1) Projection에 사용할 attribute name 구성
    Map<String, String> names = commonExpressionNames();

    // 2) 부모 댓글 아이디 조건값 구성
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
        CommentDdbTokens.VALUE_PARENT_COMMENT_ID,
        CommentItemMapper.stringAttr(query.getCommentId()));

    // 3) 부모 댓글 기준 답글 페이지 조회 QueryRequest 생성
    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .indexName(CommentDdbSchema.INDEX_PARENT_COMMENT_ID_CREATED_AT)
        .keyConditionExpression(CommentDdbExpressions.keyConditionParentCommentId())
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .projectionExpression(projectionExpression())
        .scanIndexForward(true)
        .limit(size);

    // 4) 커서가 존재하면 이전 조회 지점 이후부터 조회
    if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
      builder.exclusiveStartKey(lastEvaluatedKey);
    }

    // 5) 최종 QueryRequest 반환
    return builder.build();
  }

  private static Map<String, String> commonExpressionNames() {
    // 1) 댓글 조회 ProjectionExpression에서 사용할 attribute name 매핑
    Map<String, String> names = new HashMap<>();
    names.put(CommentDdbTokens.NAME_ID, CommentDdbSchema.FIELD_ID);
    names.put(CommentDdbTokens.NAME_POST_ID, CommentDdbSchema.FIELD_POST_ID);
    names.put(
        CommentDdbTokens.NAME_PARENT_COMMENT_ID,
        CommentDdbSchema.FIELD_PARENT_COMMENT_ID);
    names.put(CommentDdbTokens.NAME_ROOT_COMMENT_ID, CommentDdbSchema.FIELD_ROOT_COMMENT_ID);
    names.put(CommentDdbTokens.NAME_USER_SUB, CommentDdbSchema.FIELD_USER_SUB);
    names.put(CommentDdbTokens.NAME_CONTENT, CommentDdbSchema.FIELD_CONTENT);
    names.put(CommentDdbTokens.NAME_REPLY_COUNT, CommentDdbSchema.FIELD_REPLY_COUNT);
    names.put(CommentDdbTokens.NAME_CREATED_AT, CommentDdbSchema.FIELD_CREATED_AT);
    names.put(CommentDdbTokens.NAME_UPDATED_AT, CommentDdbSchema.FIELD_UPDATED_AT);
    names.put(CommentDdbTokens.NAME_VER, CommentDdbSchema.FIELD_VER);
    return names;
  }

  private static String projectionExpression() {
    // 1) 댓글 조회 시 필요한 필드만 ProjectionExpression으로 구성
    return String.join(
        ", ",
        CommentDdbTokens.NAME_ID,
        CommentDdbTokens.NAME_POST_ID,
        CommentDdbTokens.NAME_PARENT_COMMENT_ID,
        CommentDdbTokens.NAME_ROOT_COMMENT_ID,
        CommentDdbTokens.NAME_USER_SUB,
        CommentDdbTokens.NAME_CONTENT,
        CommentDdbTokens.NAME_REPLY_COUNT,
        CommentDdbTokens.NAME_CREATED_AT,
        CommentDdbTokens.NAME_UPDATED_AT,
        CommentDdbTokens.NAME_VER);
  }
}
