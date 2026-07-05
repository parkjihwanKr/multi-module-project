package com.memecommerce.commerce.metric.infra.export.repository;

import com.memecommerce.commerce.metric.domain.CommerceMetric;
import com.memecommerce.commerce.metric.domain.CommerceMetricType;
import com.memecommerce.commerce.metric.infra.export.schema.CommerceMetricDdbExpressions;
import com.memecommerce.commerce.metric.infra.export.schema.CommerceMetricDdbSchema;
import com.memecommerce.commerce.metric.infra.export.support.CommerceMetricRepositorySupport;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class CommerceMetricOutboundDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public CommerceMetricOutboundDdbAdapterV1(DynamoDbClient dynamoDbClient, String table) {
    this.dynamoDbClient = CommerceMetricRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = CommerceMetricRepositorySupport.requireTable(table);
  }

  public long incrementViewCount(String targetType, String targetId, Instant now) {
    CommerceMetricType type = CommerceMetricType.from(targetType);
    String id = requireMetricId(type, targetId);

    UpdateItemResponse response =
        dynamoDbClient.updateItem(
            UpdateItemRequest.builder()
                .tableName(table)
                .key(CommerceMetricDdbSchema.key(id))
                .updateExpression(CommerceMetricDdbExpressions.updateIncrementViewCount())
                .expressionAttributeNames(CommerceMetricDdbExpressions.namesForIncrement())
                .expressionAttributeValues(
                    CommerceMetricDdbExpressions.valuesForIncrement(type, targetId, now))
                .returnValues(ReturnValue.UPDATED_NEW)
                .build());

    return longValue(response.attributes(), CommerceMetricDdbSchema.FIELD_VIEW_COUNT);
  }

  public long getViewCount(String targetType, String targetId) {
    CommerceMetricType type = CommerceMetricType.from(targetType);
    String id = requireMetricId(type, targetId);

    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(CommerceMetricDdbSchema.key(id))
                    .build())
            .item();

    if (item == null || item.isEmpty()) {
      return 0L;
    }
    return longValue(item, CommerceMetricDdbSchema.FIELD_VIEW_COUNT);
  }

  private static String requireMetricId(CommerceMetricType targetType, String targetId) {
    String id = CommerceMetric.idOf(targetType, targetId);
    if (id == null) {
      throw new IllegalArgumentException("metric target is required");
    }
    return id;
  }

  private static long longValue(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item == null ? null : item.get(key);
    if (value == null || value.n() == null || value.n().isBlank()) {
      return 0L;
    }
    return Long.parseLong(value.n());
  }
}