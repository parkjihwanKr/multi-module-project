package com.memecommerce.commerce.catalog.infra.repository;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.port.usecase.command.MarkCommerceCatalogPolicyViolationCommand;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public final class CommerceCatalogModerationDdbAdapterV1 {
  private final DynamoDbClient client;
  private final String table;

  public CommerceCatalogModerationDdbAdapterV1(DynamoDbClient client, String table) {
    this.client = Objects.requireNonNull(client);
    if (table == null || table.isBlank()) throw new IllegalArgumentException("카탈로그 테이블이 필요합니다.");
    this.table = table;
  }

  public void markPolicyViolation(MarkCommerceCatalogPolicyViolationCommand command) {
    try {
      client.updateItem(UpdateItemRequest.builder()
          .tableName(table)
          .key(Map.of("id", AttributeValue.fromS(command.getId())))
          .conditionExpression("attribute_exists(#id)")
          .updateExpression("SET #status = :status, catalogStatus = :catalogStatus, sourceStatus = :sourceStatus, "
              + "searchable = :hidden, policyViolationBy = if_not_exists(policyViolationBy, :actor), "
              + "policyViolationAt = if_not_exists(policyViolationAt, :at), updatedAt = :at ADD ver :one")
          .expressionAttributeNames(Map.of("#id", "id", "#status", "status"))
          .expressionAttributeValues(Map.of(
              ":status", AttributeValue.fromS("POLICY_VIOLATION"),
              ":catalogStatus", AttributeValue.fromS(command.getCatalogType() + "#POLICY_VIOLATION"),
              ":sourceStatus", AttributeValue.fromS(command.getSourceType() + "#POLICY_VIOLATION"),
              ":hidden", AttributeValue.fromBool(false),
              ":actor", AttributeValue.fromS(command.getActorSub()),
              ":at", AttributeValue.fromN(Long.toString(command.getOccurredAt().toEpochMilli())),
              ":one", AttributeValue.fromN("1")))
          .build());
    } catch (ConditionalCheckFailedException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_FOUND);
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }
}
