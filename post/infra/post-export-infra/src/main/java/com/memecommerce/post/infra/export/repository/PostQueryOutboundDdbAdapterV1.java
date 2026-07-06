package com.memecommerce.post.infra.export.repository;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.infra.ddb.mapper.PostItemMapper;
import com.memecommerce.post.infra.ddb.support.PostRepositorySupport;
import com.memecommerce.post.infra.export.validator.PostOutboundValidator;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;

public class PostQueryOutboundDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final PostOutboundValidator validator;

  public PostQueryOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table,
      PostOutboundValidator validator) {
    this.dynamoDbClient = PostRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = PostRepositorySupport.requireTable(table);
    this.validator = validator;
  }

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
}
