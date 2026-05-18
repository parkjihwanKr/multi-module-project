package com.memecommerce.reaction.infra.repository;

import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.infra.constants.ReactionDdbConstants;
import com.memecommerce.reaction.infra.mapper.ReactionItemMapper;
import com.memecommerce.reaction.infra.validator.ReactionValidator;
import com.memecommerce.reaction.port.respository.ReactionAtomicRepositoryV1;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class ReactionAtomicRepositoryImplV1 implements ReactionAtomicRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final ReactionValidator validator;
  public ReactionAtomicRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, ReactionValidator validator){
    this.dynamoDbClient = ReactionRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = ReactionRepositorySupport.requireTable(table);
    this.validator = Objects.requireNonNull(validator);
  }

  @Override
  public void save(Reaction reaction) {
    // 1) 저장 로직 검증
    validator.validateSave(reaction);

    // 2) PutItemRequest 조립
    PutItemRequest request = PutItemRequest.builder()
        .tableName(table)
        .item(ReactionItemMapper.toItem(reaction))
        .conditionExpression(ReactionDdbConstants.CONDITION_ID_NOT_EXISTS)
        .expressionAttributeNames(
            Map.of(ReactionDdbConstants.NAME_ID, ReactionDdbConstants.FIELD_ID))
        .build();

    try {
      // 3) ddb putItem 요청
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException e) {
      throw new ReactionCustomException(ReactionExceptionCode.CONFLICT);
    }
  }

  @Override
  public void deleteById(String id) {
    validator.validateId(id);

    DeleteItemRequest request = DeleteItemRequest.builder()
        .tableName(table)
        .key(Map.of(ReactionDdbConstants.FIELD_ID, AttributeValue.fromS(id)))
        .conditionExpression(ReactionDdbConstants.CONDITION_ID_EXISTS)
        .expressionAttributeNames(
            Map.of(ReactionDdbConstants.NAME_ID, ReactionDdbConstants.FIELD_ID))
        .build();

    try {
      dynamoDbClient.deleteItem(request);
    } catch (ConditionalCheckFailedException e) {
      throw new ReactionCustomException(ReactionExceptionCode.NOT_FOUND);
    }
  }
}
