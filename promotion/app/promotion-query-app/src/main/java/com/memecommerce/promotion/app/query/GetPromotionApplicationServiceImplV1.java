package com.memecommerce.promotion.app.query;

import com.memecommerce.commerce.metric.port.export.service.CommerceMetricCommandOutboundPortV1;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.app.query.policy.GetPromotionPolicyImplV1;
import com.memecommerce.promotion.contract.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.GetMyPromotionPageRequest;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionRegistrationPeriodRequest;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionMonthlyScheduleRequest;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionSummaryPageRequest;
import com.memecommerce.promotion.contract.usecase.response.GetMyPromotionResponse;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionRegistrationPeriodResponse;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionMonthlyScheduleResponse;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionResponse;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionSummaryResponse;
import com.memecommerce.promotion.contract.usecase.support.PromotionResponseSupport;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionImageRef;
import com.memecommerce.promotion.domain.entity.PromotionRejectReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.query.usecase.GetMyPromotionPageQuery;
import com.memecommerce.promotion.port.query.usecase.GetPromotionSummaryPageQuery;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@RequiredArgsConstructor
public class GetPromotionApplicationServiceImplV1 implements GetPromotionApplicationServiceV1 {
  private static final String METRIC_TARGET_TYPE = "PROMOTION";
  private static final Logger LOGGER = Logger.getLogger(
      GetPromotionApplicationServiceImplV1.class.getName());

  private final PromotionQueryServiceV1 queryService;
  private final GetPromotionPolicyImplV1 policy;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final CommerceMetricCommandOutboundPortV1 commerceMetricCommandOutboundPort;

  @Override
  public PageResult<GetPromotionSummaryResponse> getSummaryPage(
      GetPromotionSummaryPageRequest request) {
    PageResult<Promotion> promotionPage =
        queryService.getPromotionSummaryPage(
            GetPromotionSummaryPageQuery.of(
                request.getPageRequest(),
                toStatusOrDefault(request.getStatus(), PromotionStatus.ACTIVE),
                request.getDisplayAt()));

    return promotionPage.mapItems(this::toSummaryResponse);
  }

  @Override
  public GetPromotionResponse get(String id) {
    Promotion promotion = queryService.getById(id);

    policy.validateGet(promotion);

    if (shouldIncrementViewCount(promotion.getStatus())) {
      incrementViewCount(promotion);
    }

    return toResponse(promotion);
  }

  @Override
  public PageResult<GetMyPromotionResponse> getMyPromotionPage(GetMyPromotionPageRequest request) {
    userQueryOutboundPort.validateSellerOrAdminOrThrow(request.getSub());

    PageResult<Promotion> promotionPage =
        queryService.getMyPromotionPage(
            GetMyPromotionPageQuery.of(
                request.getSub(),
                request.getPageRequest(),
                toStatusOrNull(request.getStatus())));

    return promotionPage.mapItems(this::toMyPromotionResponse);
  }

  @Override
  public GetPromotionRegistrationPeriodResponse getRegistrationPeriod(
      GetPromotionRegistrationPeriodRequest request) {
    // 1) 조회 권한 검증
    userQueryOutboundPort.validateSellerOrIllustratorOrAdminOrThrow(request.getSub());

    // 2) 같은 기간 내 동일 타입 등록 수 조회
    int registeredCount =
        queryService.countOverlappingRegistrationPeriod(request.getStartAt(), request.getEndAt());

    // 3) 등록 기간 정책 검증
    policy.validateRegistrationPeriod(
        PromotionType.from(request.getType()), request.getStartAt(), request.getEndAt(),
        request.getTimeZone(), registeredCount);

    // 4) 기간 조회 결과 응답 변환
    return GetPromotionRegistrationPeriodResponse.of(
        request.getType(),
        policy.registrationLimit(PromotionType.from(request.getType())),
        registeredCount);
  }

  @Override
  public GetPromotionMonthlyScheduleResponse getMonthlySchedule(
      GetPromotionMonthlyScheduleRequest request) {
    userQueryOutboundPort.validateSellerOrIllustratorOrAdminOrThrow(request.getSub());

    PromotionType type = PromotionType.from(request.getType());
    YearMonth month = request.getMonth();
    LocalDate firstWeekStart = month.atDay(1)
        .with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    LocalDate lastWeekEnd = month.atEndOfMonth()
        .with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));

    List<Promotion> promotions = queryService.getOverlappingRegistrationPeriods(
        atStart(firstWeekStart, request.getTimeZone()), atEnd(lastWeekEnd, request.getTimeZone()));
    int limit = policy.registrationLimit(type);
    LocalDate earliestRegistrationStartDate = policy.earliestRegistrationStartDate(request.getTimeZone());
    List<GetPromotionMonthlyScheduleResponse.Week> weeks = new ArrayList<>();

    for (LocalDate weekStart = firstWeekStart;
        !weekStart.isAfter(lastWeekEnd);
        weekStart = weekStart.plusWeeks(1)) {
      if (weekStart.isBefore(earliestRegistrationStartDate)) {
        continue;
      }
      LocalDate weekEnd = weekStart.plusDays(6);
      var startAt = atStart(weekStart, request.getTimeZone());
      var endAt = atEnd(weekEnd, request.getTimeZone());
      int registeredCount = (int) promotions.stream()
          .filter(promotion -> !promotion.getStartAt().isAfter(endAt)
              && !promotion.getEndAt().isBefore(startAt))
          .count();
      weeks.add(GetPromotionMonthlyScheduleResponse.Week.of(
          weekStart.toString(), weekEnd.toString(), limit, registeredCount));
    }
    return GetPromotionMonthlyScheduleResponse.of(month.toString(), type.getCode(), weeks);
  }

  private static final LocalTime PROMOTION_START_TIME = LocalTime.MIDNIGHT;
  private static final LocalTime PROMOTION_END_TIME = LocalTime.of(23, 59);

  private static java.time.Instant atStart(LocalDate date, ZoneId timeZone) {
    return date.atTime(PROMOTION_START_TIME).atZone(timeZone).toInstant();
  }

  private static java.time.Instant atEnd(LocalDate date, ZoneId timeZone) {
    return date.atTime(PROMOTION_END_TIME).atZone(timeZone).toInstant();
  }

  private GetPromotionSummaryResponse toSummaryResponse(Promotion promotion) {
    return GetPromotionSummaryResponse.of(
        promotion.getId(),
        promotion.getTargetType().getCode(),
        promotion.getTargetId(),
        promotion.getTargetName(),
        promotion.getUserSub(),
        promotion.getType().getCode(),
        statusCode(promotion.getStatus()),
        promotion.getTitle(),
        promotion.getDescription(),
        PromotionResponseSupport.decimal(promotion.getPromotionFee()),
        PromotionResponseSupport.isoInstant(promotion.getStartAt()),
        PromotionResponseSupport.isoInstant(promotion.getEndAt()),
        PromotionResponseSupport.isoInstant(promotion.getCreatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getUpdatedAt()));
  }

  private GetPromotionResponse toResponse(Promotion promotion) {
    return GetPromotionResponse.of(
        promotion.getId(),
        promotion.getTargetType().getCode(),
        promotion.getTargetId(),
        promotion.getTargetName(),
        promotion.getUserSub(),
        promotion.getType().getCode(),
        statusCode(promotion.getStatus()),
        statusCode(promotion.getPreviousStatus()),
        cancelReasonCode(promotion.getCancelReason()),
        rejectReasonCode(promotion.getRejectReason()),
        promotion.getRejectReasonDetail(),
        promotion.getTitle(),
        promotion.getDescription(),
        PromotionResponseSupport.decimal(promotion.getPromotionFee()),
        PromotionResponseSupport.isoInstant(promotion.getStartAt()),
        PromotionResponseSupport.isoInstant(promotion.getEndAt()),
        PromotionResponseSupport.isoInstant(promotion.getCreatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getUpdatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getDeletedAt()),
        toImageResponse(promotion.getImageRef()))
        .withMobileImageRef(toImageResponse(promotion.getMobileImageRef())).withTimeSaleDetails(promotion.getTimeSaleDetails());
  }

  private static GetPromotionResponse.ImageResponse toImageResponse(PromotionImageRef imageRef) {
    if (imageRef == null) {
      return null;
    }
    return GetPromotionResponse.ImageResponse.of(
        imageRef.getFileId(),
        imageRef.getBucket(),
        imageRef.getKey(),
        imageRef.getContentType(),
        imageRef.getSize(),
        imageRef.isPrimary(),
        imageRef.getStatus().getCode(),
        imageRef.getRejectReason(),
        PromotionResponseSupport.isoInstant(imageRef.getCreatedAt()),
        PromotionResponseSupport.isoInstant(imageRef.getUpdatedAt()));
  }

  private GetMyPromotionResponse toMyPromotionResponse(Promotion promotion) {
    return GetMyPromotionResponse.of(
        promotion.getId(),
        promotion.getTargetType().getCode(),
        promotion.getTargetId(),
        promotion.getTargetName(),
        promotion.getUserSub(),
        promotion.getType() == null ? null : promotion.getType().name(),
        statusCode(promotion.getStatus()),
        statusCode(promotion.getPreviousStatus()),
        cancelReasonCode(promotion.getCancelReason()),
        rejectReasonCode(promotion.getRejectReason()),
        promotion.getRejectReasonDetail(),
        promotion.getTitle(),
        promotion.getDescription(),
        PromotionResponseSupport.decimal(promotion.getPromotionFee()),
        PromotionResponseSupport.isoInstant(promotion.getStartAt()),
        PromotionResponseSupport.isoInstant(promotion.getEndAt()),
        PromotionResponseSupport.isoInstant(promotion.getCreatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getUpdatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getDeletedAt()));
  }

  private static String statusCode(PromotionStatus status) {
    return status == null ? null : status.getCode();
  }

  private static boolean shouldIncrementViewCount(PromotionStatus status) {
    return status != PromotionStatus.FINALS_PENDING
        && status != PromotionStatus.FINALS_REQUESTER_PENDING;
  }

  private void incrementViewCount(Promotion promotion) {
    try {
      commerceMetricCommandOutboundPort.incrementViewCount(METRIC_TARGET_TYPE, promotion.getId());
    } catch (RuntimeException exception) {
      // 조회수 집계 실패는 프로모션 상세 조회를 실패시키지 않는다.
      LOGGER.log(
          Level.WARNING,
          "Failed to increment promotion view count. promotionId=" + promotion.getId(),
          exception);
    }
  }

  private static PromotionStatus toStatusOrDefault(String status, PromotionStatus defaultStatus) {
    PromotionStatus parsed = toStatusOrNull(status);
    return parsed == null ? defaultStatus : parsed;
  }

  private static PromotionStatus toStatusOrNull(String status) {
    if (status == null || status.isBlank()) return null;
    if (!PromotionStatus.isValid(status)) {
      throw new IllegalArgumentException("유효하지 않은 프로모션 상태입니다.");
    }
    return PromotionStatus.fromCode(status);
  }

  private static String cancelReasonCode(PromotionCancelReason cancelReason) {
    return cancelReason == null ? null : cancelReason.getCode();
  }

  private static String rejectReasonCode(PromotionRejectReason rejectReason) {
    return rejectReason == null ? null : rejectReason.getCode();
  }
}
