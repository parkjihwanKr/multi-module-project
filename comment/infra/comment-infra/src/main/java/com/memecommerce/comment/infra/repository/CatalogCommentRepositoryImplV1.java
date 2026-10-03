package com.memecommerce.comment.infra.repository;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.infra.ddb.mapper.CommentItemMapper;
import com.memecommerce.comment.infra.ddb.schema.CommentDdbSchema;
import com.memecommerce.comment.infra.validator.CommentValidator;
import com.memecommerce.comment.port.repository.CatalogCommentRepositoryV1;
import com.memecommerce.comment.port.usecase.command.DeleteCatalogCommentCommand;
import com.memecommerce.comment.port.usecase.command.HideCatalogCommentCommand;
import com.memecommerce.comment.port.usecase.command.PatchCatalogCommentCommand;
import com.memecommerce.comment.port.usecase.command.RestoreCatalogCommentCommand;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public final class CatalogCommentRepositoryImplV1 implements CatalogCommentRepositoryV1 {
  private final DynamoDbClient ddb;
  private final String commentTable;
  private final String catalogTable;
  private final Clock clock;
  private final CommentValidator validator;

  public CatalogCommentRepositoryImplV1(DynamoDbClient ddb, String commentTable,
      String catalogTable, Clock clock, CommentValidator validator) {
    this.ddb = ddb;
    this.commentTable = commentTable;
    this.catalogTable = catalogTable;
    this.clock = clock;
    this.validator = validator;
  }

  @Override
  public boolean catalogExists(String commerceCatalogId) {
    Map<String, AttributeValue> item = ddb.getItem(GetItemRequest.builder()
        .tableName(catalogTable).key(key(commerceCatalogId))
        .consistentRead(true).projectionExpression("#status")
        .expressionAttributeNames(Map.of("#status", "status")).build()).item();
    if (item == null || item.isEmpty() || item.get("status") == null) return false;
    String status = item.get("status").s();
    return "ON_SALE".equals(status) || "SOLD_OUT".equals(status)
        || "SALE_ENDED".equals(status) || "COMING_SOON".equals(status);
  }

  @Override
  public void create(Comment comment) {
    validator.validateCreate(comment);
    if (comment.getParentCommentId() == null) {
      ddb.putItem(PutItemRequest.builder().tableName(commentTable)
          .item(CommentItemMapper.toItem(comment))
          .conditionExpression("attribute_not_exists(id)").build());
      return;
    }
    ddb.transactWriteItems(TransactWriteItemsRequest.builder().transactItems(
        TransactWriteItem.builder().put(Put.builder().tableName(commentTable)
            .item(CommentItemMapper.toItem(comment))
            .conditionExpression("attribute_not_exists(id)").build()).build(),
        TransactWriteItem.builder().update(Update.builder().tableName(commentTable)
            .key(key(comment.getParentCommentId()))
            .conditionExpression("attribute_exists(id) AND commerceCatalogId = :catalogId")
            .updateExpression("SET replyCount = if_not_exists(replyCount, :zero) + :one, "
                + "ver = if_not_exists(ver, :zero) + :one")
            .expressionAttributeValues(Map.of(
                ":catalogId", s(comment.getCommerceCatalogId()),
                ":zero", n(0), ":one", n(1))).build()).build()).build());
  }

  @Override
  public Optional<Comment> get(String id) {
    validator.validateId(id);
    Map<String, AttributeValue> item = ddb.getItem(GetItemRequest.builder()
        .tableName(commentTable).key(key(id)).consistentRead(true).build()).item();
    return item == null || item.isEmpty() ? Optional.empty()
        : Optional.of(CommentItemMapper.toDomain(item));
  }

  @Override
  public PageResult<Comment> getPage(String commerceCatalogId, PageRequest pageRequest) {
    return page(CommentDdbSchema.INDEX_COMMERCE_CATALOG_ID_CREATED_AT,
        "commerceCatalogId", commerceCatalogId, true, pageRequest);
  }

  @Override
  public PageResult<Comment> getReplies(String commentId, PageRequest pageRequest) {
    return page(CommentDdbSchema.INDEX_PARENT_COMMENT_ID_CREATED_AT,
        "parentCommentId", commentId, false, pageRequest);
  }

  private PageResult<Comment> page(String index, String field, String value,
      boolean topLevel, PageRequest request) {
    int size = request.clampSize(PageRequestDefaults.MIN_SIZE, PageRequestDefaults.MAX_SIZE);
    Map<String, AttributeValue> cursor = CursorCodec.decode(request.getCursor());
    List<Comment> items = new ArrayList<>(size);
    do {
      QueryRequest.Builder query = QueryRequest.builder().tableName(commentTable)
          .indexName(index).keyConditionExpression("#target = :target")
          .expressionAttributeNames(topLevel
              ? Map.of("#target", field, "#parent", "parentCommentId")
              : Map.of("#target", field))
          .expressionAttributeValues(Map.of(":target", s(value)))
          .scanIndexForward(false).limit(size - items.size());
      if (topLevel) query.filterExpression("attribute_not_exists(#parent)");
      if (cursor != null && !cursor.isEmpty()) query.exclusiveStartKey(cursor);
      QueryResponse response = ddb.query(query.build());
      response.items().stream().map(CommentItemMapper::toDomain).forEach(items::add);
      cursor = response.lastEvaluatedKey();
    } while (items.size() < size && cursor != null && !cursor.isEmpty());
    String next = CursorCodec.encode(cursor);
    return PageResult.of(items, next, next != null);
  }

  @Override
  public Comment patch(PatchCatalogCommentCommand command) {
    Comment comment = command.comment();
    String content = command.content();
    Integer rating = command.rating();
    String update = rating == null
        ? "SET #content = :content, updatedAt = :now, ver = ver + :one"
        : "SET #content = :content, rating = :rating, updatedAt = :now, ver = ver + :one";
    var values = new java.util.HashMap<String, AttributeValue>();
    values.put(":content", s(content));
    values.put(":now", n(clock.millis()));
    values.put(":one", n(1));
    values.put(":sub", s(comment.getUserSub()));
    values.put(":visible", s("VISIBLE"));
    values.put(":expectedVer", n(comment.getVer()));
    if (rating != null) values.put(":rating", n(rating));
    try {
      return CommentItemMapper.toDomain(ddb.updateItem(UpdateItemRequest.builder()
          .tableName(commentTable).key(key(comment.getId()))
          .conditionExpression("userSub = :sub AND moderationStatus = :visible "
              + "AND ver = :expectedVer")
          .updateExpression(update).expressionAttributeNames(Map.of("#content", "content"))
          .expressionAttributeValues(values).returnValues(ReturnValue.ALL_NEW).build()).attributes());
    } catch (ConditionalCheckFailedException exception) {
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);
    }
  }

  @Override
  public void hide(HideCatalogCommentCommand command) {
    Comment comment = command.comment();
    String reason = command.reason();
    ddb.updateItem(UpdateItemRequest.builder().tableName(commentTable).key(key(comment.getId()))
        .conditionExpression("attribute_exists(id) AND moderationStatus = :visible "
            + "AND ver = :expectedVer")
        .updateExpression("SET moderationStatus = :hidden, moderationReason = :reason, "
            + "updatedAt = :now, ver = ver + :one")
        .expressionAttributeValues(Map.of(":visible", s("VISIBLE"), ":hidden", s("HIDDEN"),
            ":reason", s(reason), ":now", n(clock.millis()),
            ":expectedVer", n(comment.getVer()), ":one", n(1))).build());
  }

  @Override
  public void restore(RestoreCatalogCommentCommand command) {
    Comment comment = command.comment();
    ddb.updateItem(UpdateItemRequest.builder().tableName(commentTable).key(key(comment.getId()))
        .conditionExpression("moderationStatus = :hidden AND ver = :expectedVer")
        .updateExpression("SET moderationStatus = :visible, updatedAt = :now, "
            + "ver = ver + :one REMOVE moderationReason")
        .expressionAttributeValues(Map.of(":hidden", s("HIDDEN"), ":visible", s("VISIBLE"),
            ":now", n(clock.millis()), ":expectedVer", n(comment.getVer()),
            ":one", n(1))).build());
  }

  @Override
  public void deleteByAuthor(DeleteCatalogCommentCommand command) {
    Comment comment = command.comment();
    String userSub = command.sub();
    ddb.updateItem(UpdateItemRequest.builder().tableName(commentTable).key(key(comment.getId()))
        .conditionExpression("userSub = :sub AND attribute_exists(commerceCatalogId) "
            + "AND ver = :expectedVer AND moderationStatus <> :deleted")
        .updateExpression("SET moderationStatus = :deleted, #content = :content, "
            + "updatedAt = :now, ver = ver + :one")
        .expressionAttributeNames(Map.of("#content", "content"))
        .expressionAttributeValues(Map.of(":sub", s(userSub), ":deleted", s("AUTHOR_DELETED"),
            ":content", s("작성자가 삭제한 후기입니다."), ":now", n(clock.millis()),
            ":expectedVer", n(comment.getVer()), ":one", n(1))).build());
  }

  private static Map<String, AttributeValue> key(String id) { return Map.of("id", s(id)); }
  private static AttributeValue s(String value) { return AttributeValue.fromS(value); }
  private static AttributeValue n(long value) { return AttributeValue.fromN(Long.toString(value)); }
}
