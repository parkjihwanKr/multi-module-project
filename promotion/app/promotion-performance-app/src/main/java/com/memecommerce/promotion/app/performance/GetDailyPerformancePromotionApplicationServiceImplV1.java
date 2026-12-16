package com.memecommerce.promotion.app.performance;

import com.memecommerce.commerce.metric.port.export.service.CommerceMetricQueryOutboundPortV1;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.promotion.contract.app.GetDailyPerformancePromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionPerformanceRequest;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionPerformanceResponse;
import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.performance.service.DailyPromotionPerformanceQueryServiceV1;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetDailyPerformancePromotionApplicationServiceImplV1
    implements GetDailyPerformancePromotionApplicationServiceV1 {

  private final PromotionQueryServiceV1 queryService;
  private final DailyPromotionPerformanceQueryServiceV1 dailyPerformanceQueryService;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final OrderOutboundPortV1 orderQueryOutboundPort;
  private final CommerceMetricQueryOutboundPortV1 commerceMetricQueryOutboundPort;
  private final Clock clock;

  @Override
  public GetPromotionPerformanceResponse getPerformance(GetPromotionPerformanceRequest request) {
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    Promotion promotion = queryService.getById(request.getId());
    if (!promotion.getUserSub().equals(userIdentitySnapshot.getSub())
        && !"ADMIN".equalsIgnoreCase(userIdentitySnapshot.getRole())) {
      throw new PromotionCustomException(PromotionExceptionCode.GET_PRODUCTS_FORBIDDEN);
    }

    List<DailyPromotionPerformance> dailyPerformances =
        dailyPerformanceQueryService.getList(promotion.getId());
    DailyPromotionPerformance latestPerformance = latestOf(dailyPerformances);
    Instant capturedAt = Instant.now(clock);
    long afterViewCount = resolveAfterViewCount(promotion, latestPerformance);
    long afterOrderCount = resolveAfterOrderCount(promotion, latestPerformance, capturedAt);
    long beforeViewCount = defaultCount(promotion.getBeforePromotionViewCount());
    long beforeOrderCount = defaultCount(promotion.getBeforePromotionOrderCount());
    long promotionViewCount = Math.max(0L, afterViewCount - beforeViewCount);
    long promotionOrderCount = Math.max(0L, afterOrderCount - beforeOrderCount);

    String startedAt = isoInstant(promotion.getStartAt());
    String endedAt = isoInstant(promotion.getEndAt());
    return GetPromotionPerformanceResponse.of(
        promotion.getId(),
        promotion.getTargetId(),
        promotion.getTargetType().getCode(),
        promotion.getTargetName(),
        GetPromotionPerformanceResponse.PeriodPerformanceResponse.of(
            startedAt,
            endedAt,
            promotionViewCount,
            promotionOrderCount),
        GetPromotionPerformanceResponse.ComparedPerformanceResponse.of(
            startedAt,
            endedAt,
            promotionViewCount,
            promotionOrderCount,
            beforeViewCount,
            beforeOrderCount),
        dailyPerformances.stream()
            .map(performance ->
                GetPromotionPerformanceResponse.DailyPerformanceResponse.of(
                    performance.getAggregationDate(),
                    defaultCount(performance.getDailyViewCount()),
                    defaultCount(performance.getDailyOrderCount())))
            .toList());
  }

  private long defaultCount(Long value) {
    return value == null ? 0L : value;
  }

  private long resolveAfterViewCount(
      Promotion promotion,
      DailyPromotionPerformance latestPerformance) {
    if (promotion.getAfterPromotionViewCount() != null) {
      return promotion.getAfterPromotionViewCount();
    }
    if (latestPerformance != null && latestPerformance.getCumulativeViewCount() != null) {
      return latestPerformance.getCumulativeViewCount();
    }
    return commerceMetricQueryOutboundPort.getViewCount(
        promotion.getTargetType().getCode(),
        promotion.getTargetId());
  }

  private long resolveAfterOrderCount(
      Promotion promotion,
      DailyPromotionPerformance latestPerformance,
      Instant capturedAt) {
    if (promotion.getAfterPromotionOrderCount() != null) {
      return promotion.getAfterPromotionOrderCount();
    }
    if (latestPerformance != null && latestPerformance.getCumulativeOrderCount() != null) {
      return latestPerformance.getCumulativeOrderCount();
    }
    return getOrderCount(promotion.getTargetType(), promotion.getTargetId(), capturedAt);
  }

  private DailyPromotionPerformance latestOf(List<DailyPromotionPerformance> performances) {
    if (performances == null || performances.isEmpty()) {
      return null;
    }
    return performances.get(performances.size() - 1);
  }

  private long getOrderCount(PromotionTargetType targetType, String targetId, Instant capturedAt) {
    if (targetType != PromotionTargetType.PRODUCT) {
      throw new IllegalStateException(
          targetType.getCode() + " 대상의 주문 집계 OutboundPort가 필요합니다.");
    }
    return orderQueryOutboundPort.countPaidByTargetIdUntil(targetId, capturedAt);
  }

  private static String isoInstant(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}
