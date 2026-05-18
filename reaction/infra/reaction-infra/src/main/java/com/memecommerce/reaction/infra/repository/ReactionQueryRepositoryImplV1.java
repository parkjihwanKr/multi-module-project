package com.memecommerce.reaction.infra.repository;

import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.infra.constants.ReactionDdbConstants;
import com.memecommerce.reaction.infra.mapper.ReactionItemMapper;
import com.memecommerce.reaction.infra.validator.ReactionValidator;
import com.memecommerce.reaction.port.respository.ReactionQueryRepositoryV1;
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
        .indexName(Reaction.REACTION_KEY_INDEX)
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
                    .build())
            .item();

    if (item == null || item.isEmpty()) return Optional.empty();

    return Optional.of(ReactionItemMapper.toDomain(item));
  }
}
