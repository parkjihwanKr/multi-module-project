package com.memecommerce.promotion.app.register.policy;

import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.domain.validator.PromotionPeriodWindowValidator;
import com.memecommerce.promotion.domain.validator.TimeSalePromotionPolicy;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

public class RegisterPromotionPolicyImplV1 implements RegisterPromotionPolicy {
  private static final LocalTime REQUIRED_START_TIME = LocalTime.MIDNIGHT;
  private static final LocalTime REQUIRED_END_TIME = LocalTime.of(23, 59);
  private static final LocalTime SUNDAY_REGISTRATION_BLOCK_START_TIME = LocalTime.of(22, 0);
  private static final long WEEK_DAYS = 7L;

  private final Clock clock;

  public RegisterPromotionPolicyImplV1(Clock clock) {
    this.clock = clock;
  }

  public void validateTargetSalePeriod(
      String targetStatus,
      Instant targetSaleStartAt,
      Instant targetSaleEndAt,
      Instant promotionStartAt,
      Instant promotionEndAt) {
    if (targetStatus == null
        || targetSaleStartAt == null
        || targetSaleEndAt == null
        || promotionStartAt == null
        || promotionEndAt == null
        || !targetSaleStartAt.isBefore(targetSaleEndAt)
        || !promotionStartAt.isBefore(promotionEndAt)) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_REGISTRATION_REQUEST);
    }

    if (promotionStartAt.isBefore(targetSaleStartAt) || promotionEndAt.isAfter(targetSaleEndAt)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST, "프로모션 기간은 대상 상품 판매 기간 안에 있어야 합니다.");
    }

    if ("ON_SALE".equals(targetStatus)
        && Duration.between(clock.instant(), targetSaleEndAt).compareTo(Duration.ofDays(7)) < 0) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "판매 중인 상품은 판매 종료까지 7일 이상 남아 있어야 프로모션을 등록할 수 있습니다.");
    }
  }

  public void validateTimeSaleTargetSalePeriod(
      Instant saleStart, Instant saleEnd, Instant start, Instant end) {
    if (saleStart == null || saleEnd == null || start.isBefore(saleStart) || end.isAfter(saleEnd))
      com.memecommerce.promotion.domain.validator.TimeSalePromotionPolicy.invalid(
          "타임세일 기간은 실제 상품 판매 기간 안에 있어야 합니다.");
  }

  @Override
  public void validate(
      String requesterSub,
      String promotionProductId,
      Instant startAt,
      Instant endAt,
      ZoneId timeZone,
      PromotionType type,
      int registeredCount) {

    // 1) 프로모션 등록 요청 필수값 검증
    if (requesterSub == null
        || requesterSub.isBlank()
        || promotionProductId == null
        || promotionProductId.isBlank()
        || startAt == null
        || endAt == null) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_REGISTRATION_REQUEST);
    }

    // 5) 프로모션 기간의 시작/종료 순서 검증
    if (!startAt.isBefore(endAt)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST, "프로모션 시작 일시는 종료 일시보다 이전이어야 합니다.");
    }

    // 6) 프로모션 기간 요일/시간 검증
    if (type == PromotionType.TIME_SALE) {
      TimeSalePromotionPolicy.validatePeriod(startAt, endAt, timeZone);
      if (!startAt.isAfter(clock.instant()))
        TimeSalePromotionPolicy.invalid("타임세일 시작 시각은 현재보다 이후여야 합니다.");
      validateWeeklyCapacity(registeredCount);
      return;
    }
    PromotionPeriodWindowValidator.validate(startAt, endAt, timeZone);

    if (type == null || startAt == null || endAt == null || !startAt.isBefore(endAt)) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_REGISTRATION_REQUEST);
    }

    LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), timeZone);
    if (isRegistrationBlocked(now)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "일요일 22:00부터 23:59까지는 프로모션을 신청할 수 없습니다.");
    }

    LocalDateTime start = LocalDateTime.ofInstant(startAt, timeZone);
    LocalDateTime end = LocalDateTime.ofInstant(endAt, timeZone);

    if (start.getDayOfWeek() != DayOfWeek.MONDAY
        || !start.toLocalTime().equals(REQUIRED_START_TIME)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST, "프로모션 시작 일시는 월요일 00:00이어야 합니다.");
    }

    if (end.getDayOfWeek() != DayOfWeek.SUNDAY || !end.toLocalTime().equals(REQUIRED_END_TIME)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST, "프로모션 종료 일시는 일요일 23:59이어야 합니다.");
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

    if (registeredCount >= registrationLimit()) {
      throw new PromotionCustomException(
          PromotionExceptionCode.ALREADY_EXISTS, "같은 기간에 등록 가능한 프로모션 수량을 초과했습니다.");
    }
  }

  public void validatePromotionFee(
      PromotionType type,
      Instant startAt,
      Instant endAt,
      ZoneId timeZone,
      BigDecimal requestedFee) {
    if (type == null || startAt == null || endAt == null || requestedFee == null) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_REGISTRATION_REQUEST);
    }
    long days =
        ChronoUnit.DAYS.between(
                LocalDateTime.ofInstant(startAt, timeZone).toLocalDate(),
                LocalDateTime.ofInstant(endAt, timeZone).toLocalDate())
            + 1;
    BigDecimal expectedFee = dailyFee(type).multiply(BigDecimal.valueOf(days));
    if (requestedFee.compareTo(expectedFee) != 0) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST, "프로모션 유형과 기간에 맞지 않는 비용입니다.");
    }
  }

  public void validateWeeklyCapacity(int registeredCount) {
    if (registeredCount >= registrationLimit()) {
      throw new PromotionCustomException(
          PromotionExceptionCode.ALREADY_EXISTS, "해당 주에는 최대 7개의 프로모션만 등록할 수 있습니다.");
    }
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

  private int registrationLimit() {
    return 7;
  }

  private BigDecimal dailyFee(PromotionType type) {
    return switch (type) {
      case MAIN_BANNER -> BigDecimal.valueOf(5_000L);
      case CATEGORY_FEATURED -> BigDecimal.valueOf(2_000L);
      case SEARCH_BOOST, TIME_SALE -> BigDecimal.valueOf(1_000L);
    };
  }
}
