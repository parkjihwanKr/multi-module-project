package com.memecommerce.promotion.app;

import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSalesSnapshot;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.app.DeletePromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.PromotionCompensateApplicationServiceV1;
import com.memecommerce.promotion.port.app.RegisterPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.usecase.command.RegisterPromotionCommand;
import com.memecommerce.promotion.port.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.port.usecase.response.RegisterPromotionResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RegisterPromotionApplicationServiceImplV1 implements
    RegisterPromotionApplicationServiceV1 {

  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final PromotionPolicies policies;

  private final ProductQueryOutboundPortV1 productQueryOutboundPort;

  @Override
  public RegisterPromotionResponse register(RegisterPromotionRequest request) {
    // 1) 프로모션 대상 상품 스냅샷 조회
    ProductSalesSnapshot productSalesSnapshot =
        productQueryOutboundPort.getOnSalesSnapshot(request.getProductId());

    // 2) 프로모션 등록 정책 검증
    policies.validateRegister(
        request.getSub(),
        request.getProductId(),
        productSalesSnapshot.getId(),
        productSalesSnapshot.getOwnerSub(),
        productSalesSnapshot.getSaleStartAt(),
        productSalesSnapshot.getSaleEndAt(),
        request.getStartAt(),
        request.getEndAt());

    // 3) Promotion 등록 처리
    int registeredCount =
        queryService.countOverlappingRegistrationPeriod(
            request.getType(), request.getStartAt(), request.getEndAt());
    policies.validateRegistrationPeriod(
        request.getType(), request.getStartAt(), request.getEndAt(), registeredCount);
    policies.validateRegistrationPeriodCapacity(request.getType(), registeredCount);

    Promotion promotion = commandService.register(RegisterPromotionCommand.from(request));

    // 4) 등록 결과 응답 변환
    return RegisterPromotionResponse.from(promotion);
  }
}
