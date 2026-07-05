package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ProcessDailyPromotionPerformanceRequest {
  private final String promotionId;
  private final LocalDate aggregationDate;

  @Builder
  private ProcessDailyPromotionPerformanceRequest(String promotionId, String aggregationDate) {
    this.promotionId = ValidationAssert.requireNonBlank("promotionId", promotionId);
    this.aggregationDate = parseAggregationDate(aggregationDate);
  }

  public static ProcessDailyPromotionPerformanceRequest of(
      String promotionId, String aggregationDate) {
    return ProcessDailyPromotionPerformanceRequest.builder()
        .promotionId(promotionId)
        .aggregationDate(aggregationDate)
        .build();
  }

  private static LocalDate parseAggregationDate(String aggregationDate) {
    String value = ValidationAssert.requireNonBlank("aggregationDate", aggregationDate);
    try {
      return LocalDate.parse(value);
    } catch (DateTimeParseException exception) {
      throw new IllegalArgumentException("aggregationDate는 yyyy-MM-dd 형식이어야 합니다.");
    }
  }
}
