package com.memecommerce.commerce.metric.infra.export.schema;

final class CommerceMetricDdbTokens {
  static final String NAME_TARGET_TYPE = "#targetType";
  static final String NAME_TARGET_ID = "#targetId";
  static final String NAME_VIEW_COUNT = "#viewCount";
  static final String NAME_CREATED_AT = "#createdAt";
  static final String NAME_UPDATED_AT = "#updatedAt";

  static final String VALUE_TARGET_TYPE = ":targetType";
  static final String VALUE_TARGET_ID = ":targetId";
  static final String VALUE_ZERO = ":zero";
  static final String VALUE_ONE = ":one";
  static final String VALUE_NOW = ":now";

  private CommerceMetricDdbTokens() {}
}