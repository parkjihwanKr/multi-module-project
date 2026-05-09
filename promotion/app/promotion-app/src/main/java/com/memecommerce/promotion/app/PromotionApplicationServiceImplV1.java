package com.memecommerce.promotion.app;

import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendPromotionDraftCommand;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.query.GetPaymentQuery;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSalesSnapshot;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.app.PromotionApplicationServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.RegisterPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.SoftDeleteOrRestorePromotionCommand;
import com.memecommerce.promotion.port.usecase.query.GetPromotionListQuery;
import com.memecommerce.promotion.port.usecase.request.ApplyPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.CompletePromotionPaymentRequest;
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
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionApplicationServiceImplV1 implements PromotionApplicationServiceV1 {

  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final PromotionPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final PaymentQueryOutboundPortV1 paymentQueryOutboundPort;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

  @Override
  public RegisterPromotionResponse register(RegisterPromotionRequest request) {
    // 1) 현재 상품이 존재하는지 확인
    ProductSalesSnapshot productSalesSnapshot =
        productQueryOutboundPort.getOnSalesSnapshot(request.getProductId());

    // 2) 정책 상 상품을 등록할 수 있는지 확인
    policies.validateRegister(
        request.getSub(),
        request.getProductId(),
        productSalesSnapshot.getId(),
        productSalesSnapshot.getOwnerSub(),
        productSalesSnapshot.getSaleStartAt(),
        productSalesSnapshot.getSaleEndAt(),
        request.getStartAt(),
        request.getEndAt());

    // 3) 상품 PAYMENT_PENDING 상태로 등록
    Promotion promotion = commandService.register(
        RegisterPromotionCommand.from(request));

    // 4) 응답
    return RegisterPromotionResponse.from(promotion);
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
  public PatchPromotionResponse completePayment(CompletePromotionPaymentRequest request) {
    Promotion before = queryService.getById(request.getId());

    PaymentSnapshot paymentSnapshot =
        paymentQueryOutboundPort.get(
            GetPaymentQuery.of(
                before.getId(),
                before.getProductId(),
                request.getPaymentKeyId()));

    policies.validatePaymentCompleted(before, paymentSnapshot);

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
  }

  @Override
  public PatchPromotionResponse reject(RejectPromotionRequest request) {
    userQueryOutboundPort.validAdminRole(request.getSub());

    Promotion before = queryService.getById(request.getId());
    policies.validateReject(before.getStatus(), request.getCancelReason());

    Promotion after = commandService.patch(
        PatchPromotionCommand.reject(request, before));
    return PatchPromotionResponse.from(after);
  }

  @Override
  public PatchPromotionResponse apply(ApplyPromotionRequest request) {
    userQueryOutboundPort.validAdminRole(request.getSub());

    Promotion before = queryService.getById(request.getId());
    policies.validateApply(before.getStatus(), null);

    Promotion after = commandService.patch(
        PatchPromotionCommand.apply(request, before));
    return PatchPromotionResponse.from(after);
  }

  @Override
  public GetPromotionListResponse getPromotionList(GetPromotionListRequest request) {
    productQueryOutboundPort.getOnSalesSnapshot(request.getProductId());

    List<Promotion> promotionList
        = queryService.getList(GetPromotionListQuery.from(request));

    return GetPromotionListResponse.from(promotionList);
  }

  @Override
  public void softDeleteOrRestore(SoftDeleteOrRestorePromotionRequest request){
    userQueryOutboundPort.validateSellerOrThrow(request.getSub());
    Promotion before = queryService.getById(request.getId());
    // softDelete 요청인데, 삭제된 기록이 있을 때
    if (before.getDeletedAt() != null && !request.isFlags())
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT);
    // restore 요청인데, 삭제된 기록이 없을 때 (isFlags == true)
    if (before.getDeletedAt() == null && request.isFlags())
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT);
    SoftDeleteOrRestorePromotionCommand command
        = SoftDeleteOrRestorePromotionCommand.from(request);
    if (request.isFlags()) commandService.restore(command);
    else commandService.softDelete(command);
  }
}
