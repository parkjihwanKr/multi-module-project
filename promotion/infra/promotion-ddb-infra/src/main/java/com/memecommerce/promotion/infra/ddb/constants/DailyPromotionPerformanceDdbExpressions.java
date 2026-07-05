package com.memecommerce.promotion.infra.ddb.constants;

import com.memecommerce.promotion.infra.ddb.schema.DailyPromotionPerformanceDdbSchema;
import java.util.Map;

public final class DailyPromotionPerformanceDdbExpressions {
  private DailyPromotionPerformanceDdbExpressions() {}

  public static final String NAME_PROMOTION_ID = DailyPromotionPerformanceDdbTokens.NAME_PROMOTION_ID;
  public static final String NAME_AGGREGATION_DATE =
      DailyPromotionPerformanceDdbTokens.NAME_AGGREGATION_DATE;
  public static final String VALUE_PROMOTION_ID = DailyPromotionPerformanceDdbTokens.VALUE_PROMOTION_ID;
  public static final String VALUE_DATE = DailyPromotionPerformanceDdbTokens.VALUE_DATE;

  public static String conditionAbsentKey() {
    return "attribute_not_exists(" + NAME_PROMOTION_ID + ") AND attribute_not_exists("
        + NAME_AGGREGATION_DATE + ")";
  }

  public static String keyPromotionId() {
    return NAME_PROMOTION_ID + " = " + VALUE_PROMOTION_ID;
  }

  public static String keyPromotionIdAndDateBefore() {
    return keyPromotionId() + " AND " + NAME_AGGREGATION_DATE + " < " + VALUE_DATE;
  }

  public static Map<String, String> keyNames() {
    return Map.of(
        NAME_PROMOTION_ID, DailyPromotionPerformanceDdbSchema.FIELD_PROMOTION_ID,
        NAME_AGGREGATION_DATE, DailyPromotionPerformanceDdbSchema.FIELD_AGGREGATION_DATE);
  }

  public static Map<String, String> promotionIdName() {
    return Map.of(NAME_PROMOTION_ID, DailyPromotionPerformanceDdbSchema.FIELD_PROMOTION_ID);
  }
}
