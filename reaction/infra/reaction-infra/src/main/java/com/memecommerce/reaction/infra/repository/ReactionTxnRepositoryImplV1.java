package com.memecommerce.reaction.infra.repository;

import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.infra.constants.ReactionDdbConstants;
import com.memecommerce.reaction.infra.mapper.ReactionItemMapper;
import com.memecommerce.reaction.infra.validator.ReactionValidator;
import com.memecommerce.reaction.port.respository.ReactionTxnRepositoryV1;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Delete;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class ReactionTxnRepositoryImplV1 implements ReactionTxnRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final ReactionValidator validator;

  public ReactionTxnRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, ReactionValidator validator) {
    this.dynamoDbClient = ReactionRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = ReactionRepositorySupport.requireTable(table);
    this.validator = Objects.requireNonNull(validator);
  }

  @Override
  public void saveWithUniqueGuard(Reaction reaction) {
    validator.validate(reaction);

    TransactWriteItemsRequest request = TransactWriteItemsRequest.builder()
        .transactItems(
            TransactWriteItem.builder()
                .put(Put.builder()
                    .tableName(table)
                    .item(ReactionItemMapper.toItem(reaction))
                    .conditionExpression(ReactionDdbConstants.CONDITION_ID_NOT_EXISTS)
                    .expressionAttributeNames(
                        Map.of(ReactionDdbConstants.NAME_ID, ReactionDdbConstants.FIELD_ID))
                    .build())
                .build(),
            TransactWriteItem.builder()
                .put(Put.builder()
                    .tableName(table)
                    .item(uniqueReactionItem(reaction))
                    .conditionExpression(ReactionDdbConstants.CONDITION_ID_NOT_EXISTS)
                    .expressionAttributeNames(
                        Map.of(ReactionDdbConstants.NAME_ID, ReactionDdbConstants.FIELD_ID))
                    .build())
                .build())
        .build();

    try {
      dynamoDbClient.transactWriteItems(request);
    } catch (TransactionCanceledException e) {
      throw new ReactionCustomException(ReactionExceptionCode.ALREADY_EXISTS);
    }
  }

  @Override
  public void deleteWithUniqueGuard(Reaction reaction) {
    validator.validate(reaction);

    TransactWriteItemsRequest request = TransactWriteItemsRequest.builder()
        .transactItems(
            TransactWriteItem.builder()
                .delete(Delete.builder()
                    .tableName(table)
                    .key(ReactionRepositorySupport.pk(reaction.getId()))
                    .conditionExpression(ReactionDdbConstants.CONDITION_ID_EXISTS)
                    .expressionAttributeNames(
                        Map.of(ReactionDdbConstants.NAME_ID, ReactionDdbConstants.FIELD_ID))
                    .build())
                .build(),
            TransactWriteItem.builder()
                .delete(Delete.builder()
                    .tableName(table)
                    .key(ReactionRepositorySupport.pk(uniqueReactionId(reaction)))
                    .build())
                .build())
        .build();

    try {
      dynamoDbClient.transactWriteItems(request);
    } catch (TransactionCanceledException e) {
      throw new ReactionCustomException(ReactionExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public void patchWithUniqueGuard(Reaction before, Reaction after) {
    validator.validate(before);
    validator.validate(after);

    if (Objects.equals(before.getReactionKey(), after.getReactionKey())) {
      putExistingReaction(after);
      return;
    }

    TransactWriteItemsRequest request = TransactWriteItemsRequest.builder()
        .transactItems(
            TransactWriteItem.builder()
                .put(Put.builder()
                    .tableName(table)
                    .item(ReactionItemMapper.toItem(after))
                    .conditionExpression(ReactionDdbConstants.CONDITION_ID_EXISTS)
                    .expressionAttributeNames(
                        Map.of(ReactionDdbConstants.NAME_ID, ReactionDdbConstants.FIELD_ID))
                    .build())
                .build(),
            TransactWriteItem.builder()
                .delete(Delete.builder()
                    .tableName(table)
                    .key(ReactionRepositorySupport.pk(uniqueReactionId(before)))
                    .build())
                .build(),
            TransactWriteItem.builder()
                .put(Put.builder()
                    .tableName(table)
                    .item(uniqueReactionItem(after))
                    .conditionExpression(ReactionDdbConstants.CONDITION_ID_NOT_EXISTS)
                    .expressionAttributeNames(
                        Map.of(ReactionDdbConstants.NAME_ID, ReactionDdbConstants.FIELD_ID))
                    .build())
                .build())
        .build();

    try {
      dynamoDbClient.transactWriteItems(request);
    } catch (TransactionCanceledException e) {
      throw new ReactionCustomException(ReactionExceptionCode.CONFLICT);
    }
  }

  private void putExistingReaction(Reaction reaction) {
    TransactWriteItemsRequest request = TransactWriteItemsRequest.builder()
        .transactItems(
            TransactWriteItem.builder()
                .put(Put.builder()
                    .tableName(table)
                    .item(ReactionItemMapper.toItem(reaction))
                    .conditionExpression(ReactionDdbConstants.CONDITION_ID_EXISTS)
                    .expressionAttributeNames(
                        Map.of(ReactionDdbConstants.NAME_ID, ReactionDdbConstants.FIELD_ID))
                    .build())
                .build())
        .build();

    try {
      dynamoDbClient.transactWriteItems(request);
    } catch (TransactionCanceledException e) {
      throw new ReactionCustomException(ReactionExceptionCode.NOT_FOUND);
    }
  }

  private Map<String, AttributeValue> uniqueReactionItem(Reaction reaction) {
    return Map.of(
        ReactionDdbConstants.FIELD_ID, AttributeValue.fromS(uniqueReactionId(reaction)),
        ReactionDdbConstants.FIELD_ITEM_TYPE,
        AttributeValue.fromS(ReactionDdbConstants.ITEM_TYPE_UNIQUE_REACTION));
  }

  private String uniqueReactionId(Reaction reaction) {
    return ReactionDdbConstants.UNIQUE_REACTION_ID_PREFIX + reaction.getReactionKey();
  }
}
