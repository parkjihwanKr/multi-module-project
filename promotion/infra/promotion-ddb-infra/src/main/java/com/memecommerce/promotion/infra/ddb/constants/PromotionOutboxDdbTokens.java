package com.memecommerce.promotion.infra.ddb.constants;

final class PromotionOutboxDdbTokens {
  private PromotionOutboxDdbTokens() {}

  static final String NAME_ID = "#id";
  static final String NAME_STATUS = "#status";
  static final String NAME_UPDATED_AT = "#updatedAt";
  static final String NAME_LAST_ERROR = "#lastError";

  static final String VALUE_PENDING = ":pending";
  static final String VALUE_PUBLISHED = ":published";
  static final String VALUE_PROCESSING = ":processing";
  static final String VALUE_DONE = ":done";
  static final String VALUE_FAILED = ":failed";
  static final String VALUE_NOW = ":now";
  static final String VALUE_LAST_ERROR = ":lastError";
}
