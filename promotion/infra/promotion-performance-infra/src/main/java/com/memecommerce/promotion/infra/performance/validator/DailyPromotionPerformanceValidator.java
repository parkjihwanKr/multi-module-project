package com.memecommerce.promotion.infra.performance.validator;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class DailyPromotionPerformanceValidator {

  public void validateCreate(DailyPromotionPerformance performance) {
    if (performance == null) {
      throw required("performance");
    }
    requireNonBlank("promotionId", performance.getPromotionId());
    validateDate(performance.getAggregationDate());
    requireNonNegative("cumulativeViewCount", performance.getCumulativeViewCount());
    requireNonNegative("cumulativeOrderCount", performance.getCumulativeOrderCount());
    requireNonNegative("dailyViewCount", performance.getDailyViewCount());
    requireNonNegative("dailyOrderCount", performance.getDailyOrderCount());
    if (performance.getAggregatedAt() == null) {
      throw required("aggregatedAt");
    }
  }

  public void validateLatestBefore(String promotionId, String aggregationDate) {
    requireNonBlank("promotionId", promotionId);
    validateDate(aggregationDate);
  }

  public void validateGet(String promotionId, String aggregationDate) {
    requireNonBlank("promotionId", promotionId);
    validateDate(aggregationDate);
  }

  public void validateGetList(String promotionId) {
    requireNonBlank("promotionId", promotionId);
  }

  private void validateDate(String value) {
    requireNonBlank("aggregationDate", value);
    try {
      LocalDate.parse(value);
    } catch (DateTimeParseException exception) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_ARGUMENT, "aggregationDate");
    }
  }

  private void requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw required(fieldName);
    }
  }

  private void requireNonNegative(String fieldName, Long value) {
    if (value == null || value < 0L) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT, fieldName);
    }
  }

  public void requireNonNull(String fieldName, Object value) {
    if (value == null) {
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }

  private PromotionCustomException required(String fieldName) {
    return new PromotionCustomException(PromotionExceptionCode.REQUIRED_FIELDS, fieldName);
  }
}
