package com.memecommerce.commerce.catalog.infra.schedule.event.repository;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions;
import com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbTokens;
import com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema;
import com.memecommerce.commerce.catalog.infra.schedule.event.usecase.command.PatchCommerceCatalogSaleStatusCommand;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public final class CommerceCatalogSaleScheduleDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String commerceCatalogTable;

  public CommerceCatalogSaleScheduleDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String commerceCatalogTable) {
    this.dynamoDbClient = Objects.requireNonNull(
        dynamoDbClient, "dynamoDbClient must not be null");
    this.commerceCatalogTable = requireText(
        "commerceCatalogTable", commerceCatalogTable);
  }

  public void patchOnSaleStatus(
      PatchCommerceCatalogSaleStatusCommand command, Instant now) {
    patchStatus(command, CommerceCatalogStatus.COMING_SOON, CommerceCatalogStatus.ON_SALE, now);
  }

  public void patchSaleEndedStatus(
      PatchCommerceCatalogSaleStatusCommand command, Instant now) {
    patchStatus(command, CommerceCatalogStatus.ON_SALE, CommerceCatalogStatus.SALE_ENDED, now);
  }

  public void patchDeletedStatus(PatchCommerceCatalogSaleStatusCommand command, Instant now) {
    patchStatus(command, CommerceCatalogStatus.SALE_ENDED, CommerceCatalogStatus.DELETED, now);
  }

  private void patchStatus(
      PatchCommerceCatalogSaleStatusCommand command,
      CommerceCatalogStatus previousStatus,
      CommerceCatalogStatus nextStatus,
      Instant now) {
    Objects.requireNonNull(command, "command must not be null");
    Objects.requireNonNull(now, "now must not be null");

    CommerceCatalogSourceType sourceType =
        CommerceCatalogSourceType.fromCode(command.getSourceType());
    CommerceCatalogType catalogType = resolveCatalogType(sourceType);
    String catalogId = CommerceCatalog.idOf(sourceType, command.getSourceId());
    String nextCatalogStatus = CommerceCatalog.catalogStatusOf(catalogType, nextStatus);
    String nextSourceStatus = CommerceCatalog.sourceStatusOf(sourceType, nextStatus);

    Map<String, AttributeValue> key = Map.of(
        CommerceCatalogDdbSchema.FIELD_ID, AttributeValue.fromS(catalogId));

    Map<String, String> expressionAttributeNames = expressionAttributeNames();

    Map<String, AttributeValue> expressionAttributeValues =
        expressionAttributeValues(
            previousStatus,
            nextStatus,
            nextCatalogStatus,
            nextSourceStatus,
            now);

    String condition = CommerceCatalogDdbExpressions.conditionExistsIdAndExpectedStatus();
    if (sourceType == CommerceCatalogSourceType.PRODUCT && nextStatus == CommerceCatalogStatus.SALE_ENDED) {
      expressionAttributeValues.put(":temporary", AttributeValue.fromS("TEMPORARILY_SOLD_OUT"));
      expressionAttributeValues.put(":sold", AttributeValue.fromS("SOLD_OUT"));
      condition = condition.replace(CommerceCatalogDdbTokens.NAME_STATUS + " = " + CommerceCatalogDdbTokens.VALUE_EXPECTED_STATUS,
          CommerceCatalogDdbTokens.NAME_STATUS + " IN (" + CommerceCatalogDdbTokens.VALUE_EXPECTED_STATUS + ", :temporary, :sold)");
    }
    UpdateItemRequest updateItemRequest = UpdateItemRequest.builder()
        .tableName(commerceCatalogTable)
        .key(key)
        .conditionExpression(condition)
        .updateExpression(CommerceCatalogDdbExpressions.updateSetStatusWithoutVer())
        .expressionAttributeNames(expressionAttributeNames)
        .expressionAttributeValues(expressionAttributeValues)
        // SQS는 at-least-once 전달이므로, 앞선 시도에서 이미 상태가 바뀐 경우를 식별한다.
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDbClient.updateItem(updateItemRequest);
    } catch (ConditionalCheckFailedException exception) {
      // 원본 상태 전환 뒤 catalog 갱신 전에 실패한 메시지는 재시도된다.
      // 이때 catalog가 이미 목표 상태라면 중복 메시지이므로 성공으로 종료한다.
      if (isAlreadyAtStatus(exception.item(), nextStatus)
          || isAlreadyAtStatus(exception.item(), CommerceCatalogStatus.POLICY_VIOLATION)) {
        return;
      }
      if (sourceType == CommerceCatalogSourceType.PRODUCT && nextStatus == CommerceCatalogStatus.ON_SALE
          && (isAlreadyAtStatus(exception.item(), CommerceCatalogStatus.TEMPORARILY_SOLD_OUT)
              || isAlreadyAtStatus(exception.item(), CommerceCatalogStatus.SOLD_OUT))) return;
      throw exception;
    }
  }

  private static CommerceCatalogType resolveCatalogType(
      CommerceCatalogSourceType sourceType) {
    return switch (sourceType) {
      case PRODUCT -> CommerceCatalogType.PRODUCT;
      case EMOJI, MEME_EMOJI -> CommerceCatalogType.EMOJI_ITEM;
    };
  }

  private static Map<String, String> expressionAttributeNames() {
    Map<String, String> names = new LinkedHashMap<>();

    names.put(
        CommerceCatalogDdbTokens.NAME_ID, CommerceCatalogDdbSchema.FIELD_ID);
    names.put(
        CommerceCatalogDdbTokens.NAME_STATUS, CommerceCatalogDdbSchema.FIELD_STATUS);
    names.put(
        CommerceCatalogDdbTokens.NAME_CATALOG_STATUS, CommerceCatalogDdbSchema.FIELD_CATALOG_STATUS);
    names.put(
        CommerceCatalogDdbTokens.NAME_SOURCE_STATUS, CommerceCatalogDdbSchema.FIELD_SOURCE_STATUS);
    names.put(
        CommerceCatalogDdbTokens.NAME_SEARCHABLE, CommerceCatalogDdbSchema.FIELD_SEARCHABLE);
    names.put(
        CommerceCatalogDdbTokens.NAME_UPDATED_AT, CommerceCatalogDdbSchema.FIELD_UPDATED_AT);

    return names;
  }

  private static Map<String, AttributeValue> expressionAttributeValues(
      CommerceCatalogStatus previousStatus, CommerceCatalogStatus nextStatus,
      String nextCatalogStatus, String nextSourceStatus, Instant now) {
    Map<String, AttributeValue> values = new LinkedHashMap<>();

    values.put(
        CommerceCatalogDdbTokens.VALUE_EXPECTED_STATUS,
        AttributeValue.fromS(previousStatus.getCode())
    );
    values.put(
        CommerceCatalogDdbTokens.VALUE_STATUS,
        AttributeValue.fromS(nextStatus.getCode())
    );
    values.put(
        CommerceCatalogDdbTokens.VALUE_CATALOG_STATUS,
        AttributeValue.fromS(nextCatalogStatus)
    );
    values.put(
        CommerceCatalogDdbTokens.VALUE_SOURCE_STATUS,
        AttributeValue.fromS(nextSourceStatus)
    );
    values.put(
        CommerceCatalogDdbTokens.VALUE_SEARCHABLE,
        AttributeValue.fromBool(nextStatus.isSearchable())
    );
    values.put(
        CommerceCatalogDdbTokens.VALUE_UPDATED_AT,
        AttributeValue.fromN(Long.toString(now.toEpochMilli()))
    );

    return values;
  }

  private static boolean isAlreadyAtStatus(
      Map<String, AttributeValue> item, CommerceCatalogStatus targetStatus) {
    if (item == null || item.isEmpty()) {
      return false;
    }
    AttributeValue status = item.get(CommerceCatalogDdbSchema.FIELD_STATUS);
    return status != null && targetStatus.getCode().equals(status.s());
  }

  private static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank())
      throw new IllegalArgumentException(fieldName + " must not be blank");

    return value.trim();
  }
}
