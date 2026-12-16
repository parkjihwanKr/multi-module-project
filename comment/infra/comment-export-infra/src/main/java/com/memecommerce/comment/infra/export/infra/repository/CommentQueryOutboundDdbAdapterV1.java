package com.memecommerce.comment.infra.export.infra.repository;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.infra.ddb.mapper.CommentItemMapper;
import com.memecommerce.comment.infra.ddb.support.CommentRepositorySupport;
import com.memecommerce.comment.infra.export.infra.validator.CommentOutboundValidator;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;

public class CommentQueryOutboundDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final CommentOutboundValidator validator;

  public CommentQueryOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table,
      CommentOutboundValidator validator) {
    this.dynamoDbClient = CommentRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = CommentRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  public Optional<Comment> findById(String id) {
    // 1) 댓글 아이디 검증
    validator.validateId(id);

    // 2) PK 기준 단건 조회
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(CommentRepositorySupport.pk(id))
                    .consistentRead(true)
                    .build())
            .item();

    // 3) 조회 결과가 없으면 Optional.empty 반환
    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    // 4) DynamoDB item을 Comment 도메인 객체로 변환
    return Optional.of(CommentItemMapper.toDomain(item));
  }
}
