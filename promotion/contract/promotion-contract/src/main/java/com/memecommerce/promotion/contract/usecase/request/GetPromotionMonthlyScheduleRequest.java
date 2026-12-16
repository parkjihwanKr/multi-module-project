package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetPromotionMonthlyScheduleRequest {

  private final String sub;
  private final String type;
  private final YearMonth month;
  private final ZoneId timeZone;

  @Builder
  private GetPromotionMonthlyScheduleRequest(String sub, String type, String month, String timeZone) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.type = ValidationAssert.requireNonBlank("type", type);
    this.month = parseMonth(month);
    this.timeZone = parseTimeZone(timeZone);
  }

  public static GetPromotionMonthlyScheduleRequest of(
      String sub, String type, String month, String timeZone) {
    return GetPromotionMonthlyScheduleRequest.builder()
        .sub(sub).type(type).month(month).timeZone(timeZone).build();
  }

  private static YearMonth parseMonth(String value) {
    try {
      return YearMonth.parse(ValidationAssert.requireNonBlank("month", value));
    } catch (DateTimeParseException exception) {
      throw new IllegalArgumentException("month는 yyyy-MM 형식이어야 합니다.", exception);
    }
  }

  private static ZoneId parseTimeZone(String value) {
    try {
      return ZoneId.of(ValidationAssert.requireNonBlank("timeZone", value));
    } catch (RuntimeException exception) {
      throw new IllegalArgumentException("timeZone은 IANA 시간대여야 합니다.", exception);
    }
  }
}
