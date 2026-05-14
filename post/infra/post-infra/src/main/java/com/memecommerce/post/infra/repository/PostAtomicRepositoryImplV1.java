package com.memecommerce.post.infra.repository;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import com.memecommerce.post.infra.constant.PostDdbConstants;
import com.memecommerce.post.infra.mapper.PostItemMapper;
import com.memecommerce.post.infra.validator.PostValidator;
import com.memecommerce.post.port.repository.PostAtomicRepositoryV1;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class PostAtomicRepositoryImplV1 implements PostAtomicRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final PostValidator validator;

  public PostAtomicRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, PostValidator validator){
    this.dynamoDbClient = PostRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = PostRepositorySupport.requireTable(table);
    this.validator = Objects.requireNonNull(validator);
  }


  @Override
  public void create(Post post) {
    // 1) 결제 검증
    validator.validCreate(post);

    // 2) DDB Put 요청 조립
    PutItemRequest request = PutItemRequest.builder()
        .tableName(table)
        .item(PostItemMapper.toItem(post))
        .conditionExpression(PostDdbConstants.CONDITION_ID_NOT_EXISTS)
        .expressionAttributeNames(
            Map.of(PostDdbConstants.NAME_ID, PostDdbConstants.FIELD_ID))
        .build();

    try {
      // 3) 실제 DDB PutItem 요청
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new PostCustomException(PostExceptionCode.CONFLICT);
    }
  }
}
