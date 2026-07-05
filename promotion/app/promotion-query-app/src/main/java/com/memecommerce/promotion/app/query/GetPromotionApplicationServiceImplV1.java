package com.memecommerce.promotion.app.query;

import com.memecommerce.commerce.metric.port.export.service.CommerceMetricCommandOutboundPortV1;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.app.query.policy.GetPromotionPolicyImplV1;
import com.memecommerce.promotion.contract.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.GetMyPromotionPageRequest;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionRegistrationPeriodRequest;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionSummaryPageRequest;
import com.memecommerce.promotion.contract.usecase.response.GetMyPromotionResponse;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionRegistrationPeriodResponse;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionResponse;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionSummaryResponse;
import com.memecommerce.promotion.contract.usecase.support.PromotionResponseSupport;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.query.usecase.GetMyPromotionPageQuery;
import com.memecommerce.promotion.port.query.usecase.GetPromotionSummaryPageQuery;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetPromotionApplicationServiceImplV1 implements GetPromotionApplicationServiceV1 {
  private static final String METRIC_TARGET_TYPE = "PROMOTION";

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
                PromotionStatus.IN_PROGRESS,
                request.getDisplayAt()));

    return promotionPage.mapItems(this::toSummaryResponse);
  }

  @Override
  public GetPromotionResponse get(String id) {
    Promotion promotion = queryService.getById(id);

    policy.validateGet(promotion);

    commerceMetricCommandOutboundPort.incrementViewCount(METRIC_TARGET_TYPE, promotion.getId());

    return toResponse(promotion);
  }

  @Override
  public PageResult<GetMyPromotionResponse> getMyPromotionPage(GetMyPromotionPageRequest request) {
    userQueryOutboundPort.validateSellerOrAdminOrThrow(request.getSub());

    PageResult<Promotion> promotionPage =
        queryService.getMyPromotionPage(
            GetMyPromotionPageQuery.of(request.getSub(), request.getPageRequest()));

    return promotionPage.mapItems(this::toMyPromotionResponse);
  }

  @Override
  public GetPromotionRegistrationPeriodResponse getRegistrationPeriod(
      GetPromotionRegistrationPeriodRequest request) {
    // 1) 조회 권한 검증
    userQueryOutboundPort.validateSellerOrIllustratorOrAdminOrThrow(request.getSub());

    // 2) 같은 기간 내 동일 타입 등록 수 조회
    int registeredCount =
        queryService.countOverlappingRegistrationPeriod(
            PromotionType.from(request.getType()), request.getStartAt(), request.getEndAt());

    // 3) 등록 기간 정책 검증
    policy.validateRegistrationPeriod(
        PromotionType.from(request.getType()), request.getStartAt(), request.getEndAt(), registeredCount);

    // 4) 기간 조회 결과 응답 변환
    return GetPromotionRegistrationPeriodResponse.of(
        request.getType(),
        policy.registrationLimit(PromotionType.from(request.getType())),
        registeredCount);
  }

  private GetPromotionSummaryResponse toSummaryResponse(Promotion promotion) {
    return GetPromotionSummaryResponse.of(
        promotion.getId(),
        promotion.getTargetType().getCode(),
        promotion.getTargetId(),
        promotion.getUserSub(),
        promotion.getType().getCode(),
        promotion.getStatus().getCode(),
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
        promotion.getUserSub(),
        promotion.getType().getCode(),
        promotion.getStatus().getCode(),
        promotion.getPreviousStatus().getCode(),
        promotion.getCancelReason().getCode(),
        promotion.getTitle(),
        promotion.getDescription(),
        PromotionResponseSupport.decimal(promotion.getPromotionFee()),
        PromotionResponseSupport.isoInstant(promotion.getStartAt()),
        PromotionResponseSupport.isoInstant(promotion.getEndAt()),
        PromotionResponseSupport.isoInstant(promotion.getCreatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getUpdatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getDeletedAt()));
  }

  private GetMyPromotionResponse toMyPromotionResponse(Promotion promotion) {
    return GetMyPromotionResponse.of(
        promotion.getId(),
        promotion.getTargetType().getCode(),
        promotion.getTargetId(),
        promotion.getUserSub(),
        promotion.getType() == null ? null : promotion.getType().name(),
        promotion.getStatus().getCode(),
        promotion.getPreviousStatus().getCode(),
        promotion.getCancelReason().getCode(),
        promotion.getTitle(),
        promotion.getDescription(),
        PromotionResponseSupport.decimal(promotion.getPromotionFee()),
        PromotionResponseSupport.isoInstant(promotion.getStartAt()),
        PromotionResponseSupport.isoInstant(promotion.getEndAt()),
        PromotionResponseSupport.isoInstant(promotion.getCreatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getUpdatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getDeletedAt()));
  }
}
