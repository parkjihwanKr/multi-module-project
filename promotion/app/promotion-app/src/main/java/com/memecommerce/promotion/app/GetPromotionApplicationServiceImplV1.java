package com.memecommerce.promotion.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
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
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetPromotionApplicationServiceImplV1 implements GetPromotionApplicationServiceV1 {
  private final PromotionQueryServiceV1 queryService;
  private final PromotionPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;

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
  public GetPromotionPerformanceResponse getPerformance(
      GetPromotionPerformanceRequest request) {
    return null;
  }
}
