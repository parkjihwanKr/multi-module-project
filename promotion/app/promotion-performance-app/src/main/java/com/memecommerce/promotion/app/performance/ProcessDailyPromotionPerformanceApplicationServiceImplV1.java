package com.memecommerce.promotion.app.performance;

import com.memecommerce.commerce.metric.port.export.service.CommerceMetricQueryOutboundPortV1;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.promotion.contract.app.ProcessDailyPromotionPerformanceApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.ProcessDailyPromotionPerformanceRequest;
import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.performance.service.DailyPromotionPerformanceCommandServiceV1;
import com.memecommerce.promotion.port.performance.service.DailyPromotionPerformanceQueryServiceV1;
import com.memecommerce.promotion.port.performance.usecase.command.DailyPromotionPerformanceCommand;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProcessDailyPromotionPerformanceApplicationServiceImplV1
    implements ProcessDailyPromotionPerformanceApplicationServiceV1 {
  private static final ZoneId AGGREGATION_ZONE = ZoneId.of("Asia/Seoul");

  private final Clock clock;
  private final PromotionQueryServiceV1 promotionQueryService;
  private final DailyPromotionPerformanceQueryServiceV1 dailyQueryService;
  private final DailyPromotionPerformanceCommandServiceV1 dailyCommandService;
  private final CommerceMetricQueryOutboundPortV1 commerceMetricQueryOutboundPort;
  private final OrderOutboundPortV1 orderQueryOutboundPort;

  @Override
  public void process(ProcessDailyPromotionPerformanceRequest request) {
    // 1) 프로모션과 집계 대상 검증
    Promotion promotion = promotionQueryService.getById(request.getPromotionId());
    validateAggregationDate(promotion, request.getAggregationDate());
    String aggregationDate = request.getAggregationDate().toString();

    if (dailyQueryService.get(promotion.getId(), aggregationDate).isPresent()) {
      return;
    }

    // 2) 대상의 현재 누적 성과 조회
    Instant aggregatedAt = Instant.now(clock);
    long cumulativeViewCount = commerceMetricQueryOutboundPort.getViewCount(
        promotion.getTargetType().getCode(), promotion.getTargetId());

    // 3) 직전 누적 성과 또는 프로모션 시작 기준값 조회
    DailyPromotionPerformance previous =
        dailyQueryService
            .getLatestBefore(promotion.getId(), aggregationDate)
            .orElse(null);
    long previousViewCount =
        previous == null
            ? defaultCount(promotion.getBeforePromotionViewCount())
            : defaultCount(previous.getCumulativeViewCount());
    long previousOrderCount =
        previous == null
            ? defaultCount(promotion.getBeforePromotionOrderCount())
            : defaultCount(previous.getCumulativeOrderCount());
    long cumulativeOrderCount =
        previousOrderCount
            + getOrderCount(promotion.getTargetType(), promotion.getTargetId(), request.getAggregationDate());

    // 4) 동일 집계일에 최초 한 번만 일별 성과 저장
    DailyPromotionPerformanceCommand command =
        DailyPromotionPerformanceCommand.of(
            promotion.getId(), aggregationDate,
            cumulativeViewCount, cumulativeOrderCount, previousViewCount,
            previousOrderCount, aggregatedAt);

    dailyCommandService.createIfAbsent(command);
  }

  private void validateAggregationDate(Promotion promotion, LocalDate aggregationDate) {
    LocalDate startDate = promotion.getStartAt().atZone(AGGREGATION_ZONE).toLocalDate();
    LocalDate endDate = promotion.getEndAt().atZone(AGGREGATION_ZONE).toLocalDate();
    if (aggregationDate.isBefore(startDate) || aggregationDate.isAfter(endDate)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_ARGUMENT,
          "aggregationDate는 프로모션 기간 안에 있어야 합니다.");
    }
  }

  private long getOrderCount(
      PromotionTargetType targetType, String targetId, LocalDate aggregationDate) {
    if (targetType != PromotionTargetType.PRODUCT) {
      return 0L;
    }
    return orderQueryOutboundPort.countPaidByTargetIdOnDate(targetId, aggregationDate);
  }

  private long defaultCount(Long value) {
    return value == null ? 0L : value;
  }
}
