package com.memecommerce.promotion.app;

import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.app.support.PromotionTargetResolver;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.service.DailyPromotionPerformanceQueryServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.snapshot.PromotionTargetSnapshot;
import com.memecommerce.promotion.port.usecase.query.GetMyPromotionPageQuery;
import com.memecommerce.promotion.port.usecase.query.GetPromotionSummaryPageQuery;
import com.memecommerce.promotion.port.usecase.request.GetMyPromotionPageRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionPerformanceRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionRegistrationPeriodRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionSummaryPageRequest;
import com.memecommerce.promotion.port.usecase.response.GetMyPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionPerformanceResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionRegistrationPeriodResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionSummaryResponse;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetPromotionApplicationServiceImplV1 implements GetPromotionApplicationServiceV1 {
  private final PromotionQueryServiceV1 queryService;
  private final DailyPromotionPerformanceQueryServiceV1 dailyPerformanceQueryService;
  private final PromotionPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final PromotionTargetResolver targetResolver;
  private final OrderQueryOutboundPortV1 orderQueryOutboundPort;
  private final Clock clock;

  @Override
  public PageResult<GetPromotionSummaryResponse> getSummaryPage(
      GetPromotionSummaryPageRequest request) {
    PageResult<Promotion> promotionPage =
        queryService.getPromotionSummaryPage(GetPromotionSummaryPageQuery.from(request));

    return promotionPage.mapItems(GetPromotionSummaryResponse::from);
  }

  @Override
  public GetPromotionResponse get(String id) {
    Promotion promotion = queryService.getById(id);

    policies.validateGet(promotion);

    return GetPromotionResponse.from(promotion);
  }

  @Override
  public PageResult<GetMyPromotionResponse> getMyPromotionPage(GetMyPromotionPageRequest request) {
    userQueryOutboundPort.validateSellerOrAdminOrThrow(request.getSub());

    PageResult<Promotion> promotionPage =
        queryService.getMyPromotionPage(
            GetMyPromotionPageQuery.of(request.getSub(), request.getPageRequest()));

    return promotionPage.mapItems(GetMyPromotionResponse::from);
  }

  @Override
  public GetPromotionRegistrationPeriodResponse getRegistrationPeriod(
      GetPromotionRegistrationPeriodRequest request) {
    // 1) 조회 권한 검증
    userQueryOutboundPort.validateSellerOrIllustratorOrAdminOrThrow(request.getSub());

    // 2) 같은 기간 내 동일 타입 등록 수 조회
    int registeredCount =
        queryService.countOverlappingRegistrationPeriod(
            request.getType(), request.getStartAt(), request.getEndAt());

    // 3) 등록 기간 정책 검증
    policies.validateRegistrationPeriod(
        request.getType(), request.getStartAt(), request.getEndAt(), registeredCount);

    // 4) 기간 조회 결과 응답 변환
    return GetPromotionRegistrationPeriodResponse.of(
        request.getType().name(),
        policies.registrationPeriodLimit(request.getType()),
        registeredCount);
  }

  @Override
  public GetPromotionPerformanceResponse getPerformance(GetPromotionPerformanceRequest request) {
    UserIdentitySnapshot userIdentitySnapshot
        = userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    Promotion promotion = queryService.getById(request.getId());
    if (!promotion.getUserSub().equals(userIdentitySnapshot.getSub())
        && !"ADMIN".equalsIgnoreCase(userIdentitySnapshot.getRole())) {
      throw new PromotionCustomException(PromotionExceptionCode.GET_PRODUCTS_FORBIDDEN);
    }

    PromotionTargetSnapshot target =
        targetResolver.get(promotion.getTargetType(), promotion.getTargetId());

    Instant capturedAt = Instant.now(clock);
    long afterViewCount =
        promotion.getAfterPromotionViewCount() == null
            ? target.requireViewCount()
            : promotion.getAfterPromotionViewCount();
    long afterOrderCount =
        promotion.getAfterPromotionOrderCount() == null
            ? getOrderCount(target.getType(), target.getId(), capturedAt)
            : promotion.getAfterPromotionOrderCount();
    long beforeViewCount = defaultCount(promotion.getBeforePromotionViewCount());
    long beforeOrderCount = defaultCount(promotion.getBeforePromotionOrderCount());
    long promotionViewCount = Math.max(0L, afterViewCount - beforeViewCount);
    long promotionOrderCount = Math.max(0L, afterOrderCount - beforeOrderCount);

    String startedAt = UseCaseSupport.isoInstant(promotion.getStartAt());
    String endedAt = UseCaseSupport.isoInstant(promotion.getEndAt());
    return GetPromotionPerformanceResponse.of(
        promotion.getId(),
        target.getId(),
        target.getType().getCode(),
        target.getName(),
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
        dailyPerformanceQueryService.getList(promotion.getId()).stream()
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

  private long getOrderCount(PromotionTargetType targetType, String targetId, Instant capturedAt) {
    if (targetType != PromotionTargetType.PRODUCT) {
      throw new IllegalStateException(
          targetType.getCode() + " 대상의 주문 집계 OutboundPort가 필요합니다.");
    }
    return orderQueryOutboundPort.countPaidByProductIdUntil(targetId, capturedAt);
  }
}
