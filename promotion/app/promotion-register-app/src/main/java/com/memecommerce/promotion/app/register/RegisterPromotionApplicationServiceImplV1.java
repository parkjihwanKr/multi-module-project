package com.memecommerce.promotion.app.register;

import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.usecase.command.PutPaymentPaymentPendingOrderOutboxCommand;
import com.memecommerce.promotion.app.register.policy.RegisterPromotionPolicyImplV1;
import com.memecommerce.promotion.contract.app.RegisterPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.contract.usecase.response.RegisterPromotionResponse;
import com.memecommerce.promotion.contract.usecase.support.PromotionResponseSupport;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.register.service.RegisterPromotionServiceV1;
import com.memecommerce.promotion.port.register.usecase.command.RegisterPromotionCommand;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.math.RoundingMode;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RegisterPromotionApplicationServiceImplV1
    implements RegisterPromotionApplicationServiceV1 {

  private final PromotionQueryServiceV1 queryService;
  private final RegisterPromotionServiceV1 service;
  private final RegisterPromotionPolicyImplV1 policy;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final OrderOutboundPortV1 orderOutboundPort;

  @Override
  public RegisterPromotionResponse register(RegisterPromotionRequest request) {
    userQueryOutboundPort.validateSellerOrAdminOrThrow(request.getSub());

    // 1) 대상 상품 판매 기간 및 판매 중 잔여 기간 검증
    policy.validateTargetSalePeriod(
        request.getTargetStatus(), request.getTargetSaleStartAt(), request.getTargetSaleEndAt());

    // 2) 프로모션 기간 중복 등록 수 조회
    int registeredCount =
        queryService.countOverlappingRegistrationPeriod(
            PromotionType.from(request.getType()), request.getStartAt(), request.getEndAt());

    // 3) 프로모션 등록 정책 검증
    policy.validate(
        request.getSub(),
        request.getTargetId(),
        request.getStartAt(),
        request.getEndAt(),
        PromotionType.from(request.getType()),
        registeredCount);

    // 4) 프로모션 등록
    Promotion promotion = service.register(
        RegisterPromotionCommand.of(
            request.getSub(), PromotionTargetType.from(request.getTargetType()),
            request.getTargetId(), request.getTargetStatus(), request.getTargetSaleStartAt(),
            request.getTargetSaleEndAt(), PromotionType.from(request.getType()),
            request.getTitle(), request.getDescription(),
            request.getPromotionFee(), request.getStartAt(),
            request.getEndAt()));

    orderOutboundPort.putPaymentPendingOutbox(
      PutPaymentPaymentPendingOrderOutboxCommand.of(
          "PROMOTION",
          "PROMOTION",
          promotion.getId(),
          promotion.getUserSub(),
          "PAYMENT_PENDING",
          promotion.getPromotionFee().setScale(0, RoundingMode.UNNECESSARY).longValueExact(),
          1L,
          "KRW",
          promotion.getTitle(),
          null));

    return RegisterPromotionResponse.of(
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
}
