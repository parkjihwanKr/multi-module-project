package com.memecommerce.commerce.metric.infra.export.support;

import com.memecommerce.commerce.metric.infra.export.schema.CommerceMetricDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class CommerceMetricRepositorySupport {
  private CommerceMetricRepositorySupport(){}

  public static String requireTable(String table) {
    if (table == null || table.isBlank())
      throw new IllegalArgumentException("dynamoDbClient table is not connected");

    return table;
  }

  public static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null)
      throw new IllegalArgumentException("dynamoDbClient is not connected");
    return dynamoDbClient;
  }

  public static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank())
      throw new IllegalArgumentException("not found id");
    return Map.of(CommerceMetricDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }
}
