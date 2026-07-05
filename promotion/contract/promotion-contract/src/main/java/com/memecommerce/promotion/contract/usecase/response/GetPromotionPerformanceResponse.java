package com.memecommerce.promotion.contract.usecase.response;

import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPromotionPerformanceResponse {

  private final String promotionId;
  private final String itemId;
  private final String itemType;
  private final String itemName;
  private final PeriodPerformanceResponse promotionPeriod;
  private final ComparedPerformanceResponse comparedPeriod;
  private final List<DailyPerformanceResponse> dailyPerformances;

  @Builder
  private GetPromotionPerformanceResponse(
      String promotionId,
      String itemId,
      String itemType,
      String itemName,
      PeriodPerformanceResponse promotionPeriod,
      ComparedPerformanceResponse comparedPeriod,
      List<DailyPerformanceResponse> dailyPerformances) {
    this.promotionId = promotionId;
    this.itemId = itemId;
    this.itemType = itemType;
    this.itemName = itemName;
    this.promotionPeriod = promotionPeriod;
    this.comparedPeriod = comparedPeriod;
    this.dailyPerformances = normalizeList(dailyPerformances);
  }

  public static GetPromotionPerformanceResponse of(
      String promotionId,
      String itemId,
      String itemType,
      String itemName,
      PeriodPerformanceResponse promotionPeriod,
      ComparedPerformanceResponse comparedPeriod,
      List<DailyPerformanceResponse> dailyPerformances) {
    return GetPromotionPerformanceResponse.builder()
        .promotionId(promotionId)
        .itemId(itemId)
        .itemName(itemName)
        .itemType(itemType)
        .promotionPeriod(promotionPeriod)
        .comparedPeriod(comparedPeriod)
        .dailyPerformances(dailyPerformances)
        .build();
  }

  private static <T> List<T> normalizeList(List<T> values) {
    return values == null ? Collections.emptyList() : values;
  }

  @Getter
  public static class PeriodPerformanceResponse {

    private final String startedAt;
    private final String endedAt;
    private final long viewCount;
    private final long orderCount;

    @Builder
    private PeriodPerformanceResponse(
        String startedAt,
        String endedAt,
        long viewCount,
        long orderCount) {
      this.startedAt = startedAt;
      this.endedAt = endedAt;
      this.viewCount = viewCount;
      this.orderCount = orderCount;
    }

    public static PeriodPerformanceResponse of(
        String startedAt,
        String endedAt,
        long viewCount,
        long orderCount) {
      return PeriodPerformanceResponse.builder()
          .startedAt(startedAt)
          .endedAt(endedAt)
          .viewCount(viewCount)
          .orderCount(orderCount)
          .build();
    }
  }

  @Getter
  public static class ComparedPerformanceResponse {

    private final String startedAt;
    private final String endedAt;
    private final long viewCount;
    private final long orderCount;
    private final long increasedViewCount;
    private final long increasedOrderCount;
    private final String increasedViewRate;
    private final String increasedOrderRate;

    @Builder
    private ComparedPerformanceResponse(
        String startedAt,
        String endedAt,
        long viewCount,
        long orderCount,
        long increasedViewCount,
        long increasedOrderCount,
        String increasedViewRate,
        String increasedOrderRate) {
      this.startedAt = startedAt;
      this.endedAt = endedAt;
      this.viewCount = viewCount;
      this.orderCount = orderCount;
      this.increasedViewCount = increasedViewCount;
      this.increasedOrderCount = increasedOrderCount;
      this.increasedViewRate = increasedViewRate;
      this.increasedOrderRate = increasedOrderRate;
    }

    public static ComparedPerformanceResponse of(
        String startedAt,
        String endedAt,
        long promotionViewCount,
        long promotionOrderCount,
        long beforePromotionViewCount,
        long beforePromotionOrderCount) {
      long increasedViewCount = promotionViewCount - beforePromotionViewCount;
      long increasedOrderCount = promotionOrderCount - beforePromotionOrderCount;

      return ComparedPerformanceResponse.builder()
          .startedAt(startedAt)
          .endedAt(endedAt)
          .viewCount(beforePromotionViewCount)
          .orderCount(beforePromotionOrderCount)
          .increasedViewCount(increasedViewCount)
          .increasedOrderCount(increasedOrderCount)
          .increasedViewRate(calculateRate(increasedViewCount, beforePromotionViewCount))
          .increasedOrderRate(calculateRate(increasedOrderCount, beforePromotionOrderCount))
          .build();
    }

    private static String calculateRate(long increasedCount, long beforeCount) {
      if (beforeCount <= 0) {
        return null;
      }

      double rate = ((double) increasedCount / beforeCount) * 100;
      return String.format("%.2f", rate);
    }
  }

  @Getter
  public static class DailyPerformanceResponse {

    private final String date;
    private final long viewCount;
    private final long orderCount;

    @Builder
    private DailyPerformanceResponse(
        String date,
        long viewCount,
        long orderCount) {
      this.date = date;
      this.viewCount = viewCount;
      this.orderCount = orderCount;
    }

    public static DailyPerformanceResponse of(
        String date,
        long viewCount,
        long orderCount) {
      return DailyPerformanceResponse.builder()
          .date(date)
          .viewCount(viewCount)
          .orderCount(orderCount)
          .build();
    }
  }
}