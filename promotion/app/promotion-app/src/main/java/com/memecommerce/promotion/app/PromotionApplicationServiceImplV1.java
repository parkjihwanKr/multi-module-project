package com.memecommerce.promotion.app;

import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendPromotionDraftCommand;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.CreateTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSalesSnapshot;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.domain.entity.Promotion;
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
import com.memecommerce.promotion.port.usecase.query.GetPromotionListQuery;
import com.memecommerce.promotion.port.usecase.request.ApplyPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.ConfirmPromotionPaymentRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionListRequest;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RejectPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.SoftDeleteOrRestorePromotionRequest;
import com.memecommerce.promotion.port.usecase.response.GetPromotionListResponse;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.RegisterPromotionResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionApplicationServiceImplV1 implements PromotionApplicationServiceV1 {
  private static final String PAYMENT_TARGET_TYPE_PROMOTION = "PROMOTION";
  private static final String PROVIDER_STATUS_DONE = "DONE";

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
    ProductSalesSnapshot productSalesSnapshot =
        productQueryOutboundPort.getOnSalesSnapshot(request.getProductId());

    policies.validateRegister(
        request.getSub(),
        request.getProductId(),
        productSalesSnapshot.getId(),
        productSalesSnapshot.getOwnerSub(),
        productSalesSnapshot.getSaleStartAt(),
        productSalesSnapshot.getSaleEndAt(),
        request.getStartAt(),
        request.getEndAt());

    Promotion promotion = commandService.register(RegisterPromotionCommand.from(request));
    return RegisterPromotionResponse.from(promotion);
  }

  @Override
  public PatchPromotionResponse confirmPayment(ConfirmPromotionPaymentRequest request) {
    Promotion before = queryService.getById(request.getId());
    policies.validateConfirmPayment(before, request);

    // Provider confirm uses promotionId as the provider orderId. Payment stores the local
    // record as PROMOTION#{promotionId}, so it stays separate from ORDER#{orderId}.
    ConfirmProviderResult providerResult =
        paymentProviderGatewayService.confirmAndApply(
            confirmApplyProviderCommand(before, request));

    try {
      if (!PROVIDER_STATUS_DONE.equalsIgnoreCase(providerResult.getProviderStatus())) {
        throw new PromotionCustomException(
            PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
            "Promotion payment is not completed by provider.");
      }

      paymentCommandOutboundPort.createTarget(
          createTargetPaymentCommand(before, request, providerResult));

      Promotion after = commandService.patch(PatchPromotionCommand.paymentCompleted(before));

      UserIdentitySnapshot adminIdentitySnapshot = userQueryOutboundPort.getAdmin();
      UserIdentitySnapshot seller = userQueryOutboundPort.getSeller(before.getUserSub());
      ProductSalesSnapshot productSalesSnapshot =
          productQueryOutboundPort.getOnSalesSnapshot(before.getProductId());
      notificationCommandOutboundPort.sendPromotionDraft(
          SendPromotionDraftCommand.of(
              adminIdentitySnapshot.getSub(),
              after.getId(),
              productSalesSnapshot.getId(),
              productSalesSnapshot.getName(),
              seller.getNickname()));

      return PatchPromotionResponse.from(after);
    } catch (Exception failure) {
      compensateApplicationService.confirmPaymentFailure(
          CompensatePromotionPaymentCommand.from(
              before,
              request,
              providerResult.getProvider(),
              providerResult.getProviderPaymentKey(),
              providerResult.getProviderStatus(),
              providerResult.getAmount(),
              failure));
      throw failure;
    }
  }

  @Override
  public PatchPromotionResponse patch(PatchPromotionRequest request) {
    Promotion before = queryService.getById(request.getId());
    ProductSalesSnapshot productSalesSnapshot =
        productQueryOutboundPort.getOnSalesSnapshot(before.getProductId());
    policies.validatePatch(before, request, productSalesSnapshot);
    Promotion after = commandService.patch(PatchPromotionCommand.from(request));
    return PatchPromotionResponse.from(after);
  }

  @Override
  public PatchPromotionResponse reject(RejectPromotionRequest request) {
    userQueryOutboundPort.validAdminRole(request.getSub());
    Promotion before = queryService.getById(request.getId());
    policies.validateReject(before.getStatus(), request.getCancelReason());
    Promotion after = commandService.patch(PatchPromotionCommand.reject(request, before));
    return PatchPromotionResponse.from(after);
  }

  @Override
  public PatchPromotionResponse apply(ApplyPromotionRequest request) {
    userQueryOutboundPort.validAdminRole(request.getSub());
    Promotion before = queryService.getById(request.getId());
    policies.validateApply(before.getStatus(), null);
    Promotion after = commandService.patch(PatchPromotionCommand.apply(request, before));
    return PatchPromotionResponse.from(after);
  }

  @Override
  public GetPromotionListResponse getPromotionList(GetPromotionListRequest request) {
    productQueryOutboundPort.getOnSalesSnapshot(request.getProductId());
    List<Promotion> promotionList =
        queryService.getList(GetPromotionListQuery.from(request));
    return GetPromotionListResponse.from(promotionList);
  }

  @Override
  public void softDeleteOrRestore(SoftDeleteOrRestorePromotionRequest request) {
    userQueryOutboundPort.validateSellerOrThrow(request.getSub());
    Promotion before = queryService.getById(request.getId());
    policies.validateSoftDeleteOrRestore(before.getDeletedAt(), request.isFlags());

    SoftDeleteOrRestorePromotionCommand command =
        SoftDeleteOrRestorePromotionCommand.from(request);

    if (request.isFlags()) commandService.restore(command);
    else commandService.softDelete(command);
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
}
