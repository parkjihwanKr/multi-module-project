package com.memecommerce.promotion.domain.validator;

import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

public final class PromotionPeriodWindowValidator {
  private static final ZoneId PROMOTION_ZONE = ZoneId.of("Asia/Seoul");
  private static final LocalTime REQUIRED_START_TIME = LocalTime.of(9, 0, 0);
  private static final LocalTime REQUIRED_END_TIME = LocalTime.of(8, 59, 0);

  private PromotionPeriodWindowValidator() {}

  public static void validate(Instant startAt, Instant endAt) {
    LocalDateTime start = LocalDateTime.ofInstant(startAt, PROMOTION_ZONE);
    LocalDateTime end = LocalDateTime.ofInstant(endAt, PROMOTION_ZONE);

    if (start.getDayOfWeek() != DayOfWeek.MONDAY
        || !start.toLocalTime().equals(REQUIRED_START_TIME)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 시작 일시는 월요일 09:00:00이어야 합니다.");
    }

    if (end.getDayOfWeek() != DayOfWeek.SUNDAY
        || !end.toLocalTime().equals(REQUIRED_END_TIME)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 종료 일시는 일요일 08:59:00이어야 합니다.");
    }
  }
}
