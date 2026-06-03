package com.memecommerce.promotion.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendPromotionDraftCommand;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.CreateTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.RefundTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.command.provider.RefundPromotionProviderCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSalesSnapshot;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.app.PromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.PromotionCompensateApplicationServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.usecase.command.CompensatePromotionPaymentCommand;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.RegisterPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.SoftDeleteOrRestorePromotionCommand;
import com.memecommerce.promotion.port.usecase.query.GetMyPromotionPageQuery;
import com.memecommerce.promotion.port.usecase.query.GetPromotionSummaryPageQuery;
import com.memecommerce.promotion.port.usecase.request.ApplyPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.ConfirmPromotionPaymentRequest;
import com.memecommerce.promotion.port.usecase.request.GetMyPromotionPageRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionRegistrationPeriodRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionSummaryPageRequest;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RejectPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RefundPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.SoftDeleteOrRestorePromotionRequest;
import com.memecommerce.promotion.port.usecase.response.GetMyPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionRegistrationPeriodResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionSummaryResponse;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.RegisterPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.RefundPromotionResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionApplicationServiceImplV1 implements PromotionApplicationServiceV1 {
  private static final String PAYMENT_TARGET_TYPE_PROMOTION = "PROMOTION";
  private static final String PROVIDER_STATUS_DONE = "DONE";
  private static final String ROLE_ADMIN = "ADMIN";

  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final PromotionPolicies policies;
  private final PromotionCompensateApplicationServiceV1 compensateApplicationService;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final PaymentQueryOutboundPortV1 paymentQueryOutboundPort;
  private final PaymentCommandOutboundPortV1 paymentCommandOutboundPort;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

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

  @Override
  public PatchPromotionResponse confirmPayment(ConfirmPromotionPaymentRequest request) {
    // 1) 결제 확정 대상 Promotion 조회
    Promotion before = queryService.getById(request.getId());

    // 2) Promotion 결제 확정 정책 검증
    policies.validateConfirmPayment(before, request);

    // 3) 외부 결제 Provider 승인 요청
    ConfirmProviderResult providerResult =
        paymentProviderGatewayService.confirmAndApply(
            confirmApplyProviderCommand(before, request));

    try {
      // 4) Provider 결제 완료 상태 검증
      if (!PROVIDER_STATUS_DONE.equalsIgnoreCase(providerResult.getProviderStatus())) {
        throw new PromotionCustomException(
            PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
            "Promotion payment is not completed by provider.");
      }

      // 5) Promotion 대상 결제 내역 저장
      paymentCommandOutboundPort.createTarget(
          createTargetPaymentCommand(before, request, providerResult));

      // 6) Promotion 결제 완료 상태로 변경
      Promotion after = commandService.patch(PatchPromotionCommand.paymentCompleted(before));

      // 7) 관리자 식별 정보 조회
      UserIdentitySnapshot adminIdentitySnapshot = userQueryOutboundPort.getAdmin();

      // 8) 판매자 식별 정보 조회
      UserIdentitySnapshot seller = userQueryOutboundPort.getSeller(before.getUserSub());

      // 9) 알림에 사용할 상품 스냅샷 조회
      ProductSalesSnapshot productSalesSnapshot =
          productQueryOutboundPort.getOnSalesSnapshot(before.getProductId());

      // 10) 관리자에게 프로모션 심사 요청 알림 발송
      notificationCommandOutboundPort.sendPromotionDraft(
          SendPromotionDraftCommand.of(
              adminIdentitySnapshot.getSub(),
              after.getId(),
              productSalesSnapshot.getId(),
              productSalesSnapshot.getName(),
              seller.getNickname()));

      // 11) 결제 확정 결과 응답 변환
      return PatchPromotionResponse.from(after);
    } catch (Exception failure) {
      // 12) 결제 승인 이후 내부 후속 처리 실패 보상 요청
      compensateApplicationService.confirmPaymentFailure(
          CompensatePromotionPaymentCommand.from(
              before,
              request,
              providerResult.getProvider(),
              providerResult.getProviderPaymentKey(),
              providerResult.getProviderStatus(),
              providerResult.getAmount(),
              failure));

      // 13) 원본 실패 예외 전파
      throw failure;
    }
  }

  @Override
  public PatchPromotionResponse patch(PatchPromotionRequest request) {
    // 1) 수정 대상 Promotion 조회
    Promotion before = queryService.getById(request.getId());

    // 2) 수정 검증에 필요한 상품 스냅샷 조회
    ProductSalesSnapshot productSalesSnapshot =
        productQueryOutboundPort.getOnSalesSnapshot(before.getProductId());

    // 3) Promotion 수정 정책 검증
    policies.validatePatch(before, request, productSalesSnapshot);

    // 4) Promotion 수정 처리
    Promotion after = commandService.patch(PatchPromotionCommand.from(request));

    // 5) 수정 결과 응답 변환
    return PatchPromotionResponse.from(after);
  }

  @Override
  public PatchPromotionResponse reject(RejectPromotionRequest request) {
    // 1) 관리자 권한 검증
    userQueryOutboundPort.validAdminRole(request.getSub());

    // 2) 거절 대상 Promotion 조회
    Promotion before = queryService.getById(request.getId());

    // 3) Promotion 거절 정책 검증
    policies.validateReject(before.getStatus(), request.getCancelReason());

    // 4) 결제 완료된 프로모션 환불
    refundPromotionPayment(
        before,
        request.getCancelReason().getCode(),
        rejectRefundIdempotencyKey(before.getId()));

    // 5) Promotion 거절 상태 변경
    Promotion after = commandService.patch(PatchPromotionCommand.reject(request, before));

    // 6) 거절 결과 응답 변환
    return PatchPromotionResponse.from(after);
  }

  @Override
  public RefundPromotionResponse refund(RefundPromotionRequest request) {
    // 1) 판매자 또는 관리자 권한 검증
    userQueryOutboundPort.validateSellerOrAdminOrThrow(request.getSub());

    // 2) 환불 대상 Promotion 조회
    Promotion before = queryService.getById(request.getId());

    // 3) 소유자 또는 관리자 검증
    validateRefundRequester(request.getSub(), before);

    // 4) 환불 가능 상태 검증
    validateRefundable(before);

    // 5) 결제 환불 처리
    PaymentSnapshot refundingPayment =
        refundPromotionPayment(
            before,
            request.getCancelReason().getCode(),
            refundIdempotencyKey(request.getIdempotencyKey()));

    // 6) Promotion 환불 완료 상태 반영
    Promotion after = commandService.patch(PatchPromotionCommand.refund(request, before));

    // 7) 환불 결과 응답 변환
    return RefundPromotionResponse.of(
        after,
        refundIdempotencyKey(request.getIdempotencyKey()),
        refundingPayment.getAmount());
  }

  @Override
  public PatchPromotionResponse apply(ApplyPromotionRequest request) {
    // 1) 관리자 권한 검증
    userQueryOutboundPort.validAdminRole(request.getSub());

    // 2) 승인 대상 Promotion 조회
    Promotion before = queryService.getById(request.getId());

    // 3) Promotion 승인 정책 검증
    policies.validateApply(before.getStatus(), null);

    // 4) Promotion 승인 상태 변경
    Promotion after = commandService.patch(PatchPromotionCommand.apply(request, before));

    // 5) 승인 결과 응답 변환
    return PatchPromotionResponse.from(after);
  }

  @Override
  public PageResult<GetPromotionSummaryResponse> getPromotionPage(
      GetPromotionSummaryPageRequest request) {
    PageResult<Promotion> promotionPage =
        queryService.getPromotionSummaryPage(GetPromotionSummaryPageQuery.from(request));

    return promotionPage.mapItems(GetPromotionSummaryResponse::from);
  }

  @Override
  public void softDeleteOrRestore(SoftDeleteOrRestorePromotionRequest request) {
    // 1) 판매자 권한 검증
    userQueryOutboundPort.validateSellerOrThrow(request.getSub());

    // 2) 삭제/복원 대상 Promotion 조회
    Promotion before = queryService.getById(request.getId());

    // 3) Promotion 삭제/복원 정책 검증
    policies.validateSoftDeleteOrRestore(before, request.isFlags());

    // 4) 삭제/복원 Command 생성
    SoftDeleteOrRestorePromotionCommand command =
        SoftDeleteOrRestorePromotionCommand.from(request);

    // 5) 요청 플래그에 따라 복원 또는 소프트 삭제 처리
    if (request.isFlags()) commandService.restore(command);
    else commandService.softDelete(command);
  }

  @Override
  public GetPromotionResponse get(String id) {
    Promotion promotion = queryService.getById(id);

    policies.validateGet(promotion);

    return GetPromotionResponse.from(promotion);
  }

  @Override
  public List<GetPromotionResponse> getMyList(String sub) {
    userQueryOutboundPort.validateSellerOrAdminOrThrow(sub);
    List<Promotion> promotions = queryService.getMyList(sub);
    return promotions.stream()
        .map(GetPromotionResponse::from)
        .toList();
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

  private ConfirmApplyProviderCommand confirmApplyProviderCommand(
      Promotion before, ConfirmPromotionPaymentRequest request) {
    return ConfirmApplyProviderCommand.builder()
        .orderId(before.getId())
        .productId(before.getProductId())
        .provider("TOSS")
        .paymentKey(request.getPaymentKey())
        .idempotencyKey(request.getIdempotencyKey())
        .productPrice(before.getPromotionFee())
        .productQty(1L)
        .totalPrice(before.getPromotionFee())
        .currency(request.getCurrency())
        .build();
  }

  private CreateTargetPaymentCommand createTargetPaymentCommand(
      Promotion before, ConfirmPromotionPaymentRequest request, ConfirmProviderResult providerResult) {
    return CreateTargetPaymentCommand.builder()
        .targetType(PAYMENT_TARGET_TYPE_PROMOTION)
        .targetId(before.getId())
        .productId(before.getProductId())
        .idempotencyKey(request.getIdempotencyKey())
        .productQty(1L)
        .provider(providerResult.getProvider())
        .amount(BigDecimal.valueOf(providerResult.getAmount()))
        .currency(providerResult.getCurrency())
        .providerPaymentKey(providerResult.getProviderPaymentKey())
        .providerStatus(providerResult.getProviderStatus())
        .paymentMethod(providerResult.getMethod())
        .approvedAt(providerResult.getApprovedAt())
        .rawReceipt(providerResult.getRawReceipt())
        .build();
  }

  private PaymentSnapshot refundPromotionPayment(
      Promotion promotion,
      String cancelReason,
      String refundIdempotencyKey) {
    PaymentSnapshot refundingPayment =
        paymentCommandOutboundPort.refundTarget(
            RefundTargetPaymentCommand.of(
                PAYMENT_TARGET_TYPE_PROMOTION,
                promotion.getId(),
                cancelReason,
                refundIdempotencyKey));

    if (refundingPayment.getPaymentKey() == null || refundingPayment.getAmount() == null) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "환불에 필요한 결제 정보가 없습니다.");
    }

    paymentProviderGatewayService.refundPromotion(
        RefundPromotionProviderCommand.of(
            promotion.getId(),
            refundingPayment.getPaymentKey(),
            cancelReason,
            refundingPayment.getProvider(),
            BigDecimal.valueOf(refundingPayment.getAmount()),
            null,
            refundIdempotencyKey));

    return refundingPayment;
  }

  private void validateRefundRequester(String sub, Promotion promotion) {
    if (promotion.getUserSub().equals(sub)) {
      return;
    }

    UserIdentitySnapshot requester = userQueryOutboundPort.getIdentitySnapshot(sub);
    if (!ROLE_ADMIN.equals(requester.getRole())) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "본인의 프로모션만 환불할 수 있습니다.");
    }
  }

  private void validateRefundable(Promotion promotion) {
    if (promotion.getStatus() != PromotionStatus.REQUESTED) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "결제 완료 후 심사 대기 상태의 프로모션만 자동 환불할 수 있습니다.");
    }
  }

  private static String refundIdempotencyKey(String clientIdempotencyKey) {
    return "REFUND_PROMOTION:" + clientIdempotencyKey;
  }

  private static String rejectRefundIdempotencyKey(String promotionId) {
    return "REFUND_PROMOTION_REJECT:" + promotionId;
  }
}
