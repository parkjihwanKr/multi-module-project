package com.memecommerce.promotion.contract.usecase.response;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetPromotionMonthlyScheduleResponse {

  private final String month;
  private final String type;
  private final List<Week> weeks;

  @Builder
  private GetPromotionMonthlyScheduleResponse(String month, String type, List<Week> weeks) {
    this.month = month;
    this.type = type;
    this.weeks = weeks == null ? List.of() : List.copyOf(weeks);
  }

  public static GetPromotionMonthlyScheduleResponse of(String month, String type, List<Week> weeks) {
    return GetPromotionMonthlyScheduleResponse.builder().month(month).type(type).weeks(weeks).build();
  }

  @Getter
  public static final class Week {
    private final String startDate;
    private final String endDate;
    private final boolean available;
    private final int limit;
    private final int registeredCount;
    private final int remainingCount;

    private Week(
        String startDate, String endDate, boolean available, int limit,
        int registeredCount, int remainingCount) {
      this.startDate = startDate;
      this.endDate = endDate;
      this.available = available;
      this.limit = limit;
      this.registeredCount = registeredCount;
      this.remainingCount = remainingCount;
    }

    public static Week of(String startDate, String endDate, int limit, int registeredCount) {
      int remainingCount = Math.max(0, limit - registeredCount);
      return new Week(startDate, endDate, remainingCount > 0, limit, registeredCount, remainingCount);
    }
  }
}
