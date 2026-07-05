package com.memecommerce.promotion.infra.ddb.schema;

public final class DailyPromotionPerformanceDdbSchema {
  private DailyPromotionPerformanceDdbSchema() {}

  public static final String FIELD_PROMOTION_ID = "promotionId";
  public static final String FIELD_AGGREGATION_DATE = "aggregationDate";
  public static final String FIELD_CUMULATIVE_VIEW_COUNT = "cumulativeViewCount";
  public static final String FIELD_CUMULATIVE_ORDER_COUNT = "cumulativeOrderCount";
  public static final String FIELD_DAILY_VIEW_COUNT = "dailyViewCount";
  public static final String FIELD_DAILY_ORDER_COUNT = "dailyOrderCount";
  public static final String FIELD_AGGREGATED_AT = "aggregatedAt";
}
