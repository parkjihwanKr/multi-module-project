package com.memecommerce.commerce.metric.infra.export.schema;

import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class CommerceMetricDdbSchema {
  public static final String FIELD_ID = "id";
  public static final String FIELD_TARGET_TYPE = "targetType";
  public static final String FIELD_TARGET_ID = "targetId";
  public static final String FIELD_VIEW_COUNT = "viewCount";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";

  private CommerceMetricDdbSchema() {}

  public static Map<String, AttributeValue> key(String id) {
    return Map.of(FIELD_ID, AttributeValue.fromS(id));
  }
}