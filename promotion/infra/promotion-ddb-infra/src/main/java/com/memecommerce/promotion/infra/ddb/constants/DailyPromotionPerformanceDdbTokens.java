package com.memecommerce.promotion.infra.ddb.constants;

final class DailyPromotionPerformanceDdbTokens {
  private DailyPromotionPerformanceDdbTokens() {}

  static final String NAME_PROMOTION_ID = "#promotionId";
  static final String NAME_AGGREGATION_DATE = "#aggregationDate";
  static final String VALUE_PROMOTION_ID = ":promotionId";
  static final String VALUE_DATE = ":date";
}
