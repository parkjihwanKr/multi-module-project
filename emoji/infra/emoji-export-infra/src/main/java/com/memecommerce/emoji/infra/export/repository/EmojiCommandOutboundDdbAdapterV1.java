package com.memecommerce.emoji.infra.export.repository;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.ddb.constants.EmojiDdbExpressions;
import com.memecommerce.emoji.infra.ddb.constants.EmojiDdbTokens;
import com.memecommerce.emoji.infra.ddb.mapper.EmojiItemMapper;
import com.memecommerce.emoji.infra.ddb.schema.EmojiDdbSchema;
import com.memecommerce.emoji.infra.ddb.support.EmojiRepositorySupport;
import com.memecommerce.emoji.infra.export.validator.EmojiQueryOutboundValidator;
import com.memecommerce.emoji.port.export.usecase.command.PatchEmojiPackStatusCommand;
import com.memecommerce.emoji.port.export.usecase.command.PatchEmojiPackOwnerNicknameCommand;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class EmojiCommandOutboundDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final EmojiQueryOutboundValidator validator;

  public EmojiCommandOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table,
      EmojiQueryOutboundValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.validator = validator;
  }

  public EmojiPack patchStatus(PatchEmojiPackStatusCommand command, Instant now) {
    return patchStatus(command, now, List.of(EmojiPackStatus.from(command.getPreviousStatus())));
  }

  /**
   * 승인 이전에 만들어진 이모지는 원본 상태가 ACTIVE로 남아 있을 수 있다.
   * 판매 시작 스케줄만 이 과거 상태까지 허용하고, 그 외 상태 전이는 기존 규칙을 유지한다.
   */
  public EmojiPack patchScheduledOnSaleStatus(PatchEmojiPackStatusCommand command, Instant now) {
    return patchStatus(command, now, List.of(EmojiPackStatus.COMING_SOON, EmojiPackStatus.ACTIVE));
  }

  public void patchOwnerNickname(PatchEmojiPackOwnerNicknameCommand command, Instant now) {
    validator.requireNonBlank("ownerSub", command.getOwnerSub());
    validator.requireNonBlank("ownerNickname", command.getOwnerNickname());
    validator.requireNonNull("now", now);

    Map<String, AttributeValue> lastEvaluatedKey = null;
    do {
      QueryRequest.Builder request = QueryRequest.builder()
          .tableName(table)
          .indexName(EmojiDdbSchema.INDEX_OWNER_BY_CREATED_AT)
          .keyConditionExpression("#ownerSub = :ownerSub")
          .expressionAttributeNames(Map.of("#ownerSub", EmojiDdbSchema.FIELD_OWNER_SUB))
          .expressionAttributeValues(Map.of(":ownerSub", AttributeValue.fromS(command.getOwnerSub())));
      if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
        request.exclusiveStartKey(lastEvaluatedKey);
      }
      QueryResponse page = dynamoDbClient.query(request.build());
      for (Map<String, AttributeValue> item : page.items()) {
        AttributeValue id = item.get(EmojiDdbSchema.FIELD_ID);
        if (id != null && id.s() != null && !id.s().isBlank()) {
          updateOwnerNickname(id.s(), command.getOwnerNickname(), now);
        }
      }
      lastEvaluatedKey = page.lastEvaluatedKey();
    } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());
  }

  private void updateOwnerNickname(String id, String ownerNickname, Instant now) {
    dynamoDbClient.updateItem(UpdateItemRequest.builder()
        .tableName(table)
        .key(EmojiRepositorySupport.pk(id))
        .conditionExpression(EmojiDdbExpressions.conditionExistsId())
        .updateExpression("SET #ownerNickname = :ownerNickname, #updatedAt = :updatedAt")
        .expressionAttributeNames(Map.of(
            EmojiDdbTokens.NAME_ID, EmojiDdbSchema.FIELD_ID,
            "#ownerNickname", EmojiDdbSchema.FIELD_OWNER_NICKNAME,
            EmojiDdbTokens.NAME_UPDATED_AT, EmojiDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            ":ownerNickname", AttributeValue.fromS(ownerNickname),
            EmojiDdbTokens.VALUE_UPDATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli()))))
        .build());
  }

  private EmojiPack patchStatus(
      PatchEmojiPackStatusCommand command, Instant now, List<EmojiPackStatus> expectedStatuses) {
    validator.requireNonBlank("id", command.getId());
    validator.requireNonBlank("previousStatus", command.getPreviousStatus());
    validator.requireNonBlank("nextStatus", command.getNextStatus());
    validator.requireNonNull("now", now);

    EmojiPackStatus nextStatus = EmojiPackStatus.from(command.getNextStatus());
    if (expectedStatuses.stream().anyMatch(status -> !status.canTransitTo(nextStatus))) {
      throw new EmojiCustomException(EmojiExceptionCode.NOT_ALLOW_UPDATE_STATUS);
    }

    String expectedStatusExpression = expectedStatuses.size() == 1
        ? EmojiDdbTokens.NAME_STATUS + " = :expectedStatus0"
        : EmojiDdbTokens.NAME_STATUS + " IN (:expectedStatus0, :expectedStatus1)";

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(EmojiRepositorySupport.pk(command.getId()))
        .conditionExpression(EmojiDdbExpressions.conditionExistsId()
            + " AND " + expectedStatusExpression)
        .updateExpression("SET " + EmojiDdbTokens.NAME_STATUS + " = " + EmojiDdbTokens.VALUE_STATUS
            + ", " + EmojiDdbTokens.NAME_UPDATED_AT + " = " + EmojiDdbTokens.VALUE_UPDATED_AT
            + " ADD " + EmojiDdbTokens.NAME_VER + " " + EmojiDdbTokens.VALUE_ONE)
        .expressionAttributeNames(Map.of(
            EmojiDdbTokens.NAME_ID, EmojiDdbSchema.FIELD_ID,
            EmojiDdbTokens.NAME_STATUS, EmojiDdbSchema.FIELD_STATUS,
            EmojiDdbTokens.NAME_UPDATED_AT, EmojiDdbSchema.FIELD_UPDATED_AT,
            EmojiDdbTokens.NAME_VER, EmojiDdbSchema.FIELD_VER))
        .expressionAttributeValues(statusValues(expectedStatuses, nextStatus, now))
        .returnValues(ReturnValue.ALL_NEW)
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return EmojiItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      // SQS at-least-once delivery: 이전 시도에서 상태 전환만 성공한 경우는 멱등 성공으로 처리한다.
      if (isAlreadyAtStatus(e.item(), nextStatus)) {
        return EmojiItemMapper.toDomain(e.item());
      }
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException e) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  private static Map<String, AttributeValue> statusValues(
      List<EmojiPackStatus> expectedStatuses, EmojiPackStatus nextStatus, Instant now) {
    Map<String, AttributeValue> values = new java.util.LinkedHashMap<>();
    for (int index = 0; index < expectedStatuses.size(); index++) {
      values.put(":expectedStatus" + index,
          AttributeValue.fromS(expectedStatuses.get(index).getCode()));
    }
    values.put(EmojiDdbTokens.VALUE_STATUS, AttributeValue.fromS(nextStatus.getCode()));
    values.put(EmojiDdbTokens.VALUE_UPDATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    values.put(EmojiDdbTokens.VALUE_ONE, AttributeValue.fromN("1"));
    return values;
  }

  private static boolean isAlreadyAtStatus(
      Map<String, AttributeValue> item, EmojiPackStatus expectedStatus) {
    if (item == null || item.isEmpty()) {
      return false;
    }
    AttributeValue status = item.get(EmojiDdbSchema.FIELD_STATUS);
    return status != null && expectedStatus.getCode().equals(status.s());
  }
}
