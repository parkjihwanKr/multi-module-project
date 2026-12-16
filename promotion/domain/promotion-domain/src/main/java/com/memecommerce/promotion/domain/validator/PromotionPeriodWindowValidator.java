package com.memecommerce.promotion.domain.validator;

import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

public final class PromotionPeriodWindowValidator {
  private static final LocalTime REQUIRED_START_TIME = LocalTime.MIDNIGHT;
  private static final LocalTime REQUIRED_END_TIME = LocalTime.of(23, 59, 0);

  private PromotionPeriodWindowValidator() {}

  public static void validate(Instant startAt, Instant endAt, ZoneId timeZone) {
    LocalDateTime start = LocalDateTime.ofInstant(startAt, timeZone);
    LocalDateTime end = LocalDateTime.ofInstant(endAt, timeZone);

    if (start.getDayOfWeek() != DayOfWeek.MONDAY
        || !start.toLocalTime().equals(REQUIRED_START_TIME)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 시작 일시는 월요일 00:00:00이어야 합니다.");
    }

    if (end.getDayOfWeek() != DayOfWeek.SUNDAY
        || !end.toLocalTime().equals(REQUIRED_END_TIME)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 종료 일시는 일요일 23:59:00이어야 합니다.");
    }
  }
}
