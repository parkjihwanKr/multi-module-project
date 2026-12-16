package com.memecommerce.promotion.app.policy.registrationperiod;

import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

public class PromotionRegistrationPeriodPolicyImplV1 implements PromotionRegistrationPeriodPolicy {
  private static final ZoneId PROMOTION_ZONE = ZoneId.of("Asia/Seoul");
  private static final LocalTime REQUIRED_START_TIME = LocalTime.MIDNIGHT;
  private static final LocalTime REQUIRED_END_TIME = LocalTime.of(23, 59);
  private static final LocalTime SUNDAY_REGISTRATION_BLOCK_START_TIME = LocalTime.of(22, 0);
  private static final long WEEK_DAYS = 7L;

  private final Clock clock;

  public PromotionRegistrationPeriodPolicyImplV1(Clock clock) {
    this.clock = clock;
  }

  @Override
  public void validate(PromotionType type, Instant startAt, Instant endAt, int registeredCount) {
    if (type == PromotionType.TIME_SALE) {
      com.memecommerce.promotion.domain.validator.TimeSalePromotionPolicy.validatePeriod(startAt, endAt, PROMOTION_ZONE);
      if (!clock.instant().isBefore(startAt))
        com.memecommerce.promotion.domain.validator.TimeSalePromotionPolicy.invalid("타임세일 시작 전에 신청해야 합니다.");
      validateCapacity(type, registeredCount);
      return;
    }
    if (type == null || startAt == null || endAt == null || !startAt.isBefore(endAt)) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_REGISTRATION_REQUEST);
    }

    LocalDateTime now = LocalDateTime.now(clock);
    if (isRegistrationBlocked(now)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "일요일 22:00부터 23:59까지는 프로모션을 신청할 수 없습니다.");
    }

    LocalDateTime start = LocalDateTime.ofInstant(startAt, PROMOTION_ZONE);
    LocalDateTime end = LocalDateTime.ofInstant(endAt, PROMOTION_ZONE);

    if (start.getDayOfWeek() != DayOfWeek.MONDAY
        || !start.toLocalTime().equals(REQUIRED_START_TIME)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 시작 일시는 월요일 00:00이어야 합니다.");
    }

    if (end.getDayOfWeek() != DayOfWeek.SUNDAY
        || !end.toLocalTime().equals(REQUIRED_END_TIME)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 종료 일시는 일요일 23:59이어야 합니다.");
    }

    long days = ChronoUnit.DAYS.between(start.toLocalDate(), end.toLocalDate()) + 1;
    if (days < WEEK_DAYS || days % WEEK_DAYS != 0) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션 기간은 월요일부터 일요일까지 일주일 단위여야 합니다.");
    }

    LocalDate earliestStartDate = nextWeekMonday(now.toLocalDate());
    if (start.toLocalDate().isBefore(earliestStartDate)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "프로모션은 현재 기간 기준 다음 주 월요일 이후 날짜만 등록할 수 있습니다.");
    }
  }

  @Override
  public void validateCapacity(PromotionType type, int registeredCount) {
    if (registeredCount >= registrationLimit(type)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.ALREADY_EXISTS,
          "같은 기간에 등록 가능한 프로모션 수량을 초과했습니다.");
    }
  }

  @Override
  public int registrationLimit(PromotionType type) {
    return 7;
  }

  private boolean isRegistrationBlocked(LocalDateTime now) {
    return now.getDayOfWeek() == DayOfWeek.SUNDAY
        && !now.toLocalTime().isBefore(SUNDAY_REGISTRATION_BLOCK_START_TIME);
  }

  private LocalDate nextWeekMonday(LocalDate date) {
    int daysUntilNextMonday =
        (DayOfWeek.MONDAY.getValue() - date.getDayOfWeek().getValue() + 7) % 7;
    if (daysUntilNextMonday == 0) {
      daysUntilNextMonday = 7;
    }
    return date.plusDays(daysUntilNextMonday);
  }
}
