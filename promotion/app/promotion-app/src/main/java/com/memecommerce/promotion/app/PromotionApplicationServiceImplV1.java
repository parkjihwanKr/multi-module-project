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
    // 1) 프로모션 대상 상품의 판매 가능 스냅샷 조회
    ProductSalesSnapshot productSalesSnapshot =
        productQueryOutboundPort.getOnSalesSnapshot(request.getProductId());

    // 2) 프로모션 등록 요청자와 상품 판매 기간 검증
    policies.validateRegister(
        request.getSub(),
        request.getProductId(),
        productSalesSnapshot.getId(),
        productSalesSnapshot.getOwnerSub(),
        productSalesSnapshot.getSaleStartAt(),
        productSalesSnapshot.getSaleEndAt(),
        request.getStartAt(),
        request.getEndAt());

    // 3) 프로모션을 결제 대기 상태로 등록
    Promotion promotion = commandService.register(
        RegisterPromotionCommand.from(request));

    // 4) 등록된 프로모션 응답 생성
    return RegisterPromotionResponse.from(promotion);
  }

  @Override
  public PatchPromotionResponse patch(PatchPromotionRequest request) {
    // 1) 수정 대상 프로모션 조회
    Promotion before = queryService.getById(request.getId());

    // 2) 프로모션 대상 상품의 판매 가능 스냅샷 조회
    ProductSalesSnapshot productSalesSnapshot =
        productQueryOutboundPort.getOnSalesSnapshot(before.getProductId());

    // 3) 프로모션 수정 가능 여부 검증
    policies.validatePatch(before, request, productSalesSnapshot);

    // 4) 프로모션 수정 처리
    Promotion after = commandService.patch(PatchPromotionCommand.from(request));

    // 5) 수정된 프로모션 응답 생성
    return PatchPromotionResponse.from(after);
  }

  @Override
  public PatchPromotionResponse completePayment(CompletePromotionPaymentRequest request) {
    // 1) 결제 완료 처리 대상 프로모션 조회
    Promotion before = queryService.getById(request.getId());

    // 2) 프로모션과 연결된 결제 스냅샷 조회
    PaymentSnapshot paymentSnapshot =
        paymentQueryOutboundPort.get(
            GetPaymentQuery.of(
                before.getId(),
                before.getProductId(),
                request.getPaymentKeyId()));

    // 3) 프로모션 결제 완료 가능 여부 검증
    policies.validatePaymentCompleted(before, paymentSnapshot);

    // 4) 프로모션 상태를 결제 완료 이후 상태로 변경
    Promotion after = commandService.patch(PatchPromotionCommand.paymentCompleted(before));

    // 5) 관리자와 판매자 식별 정보 조회
    UserIdentitySnapshot adminIdentitySnapshot = userQueryOutboundPort.getAdmin();
    UserIdentitySnapshot seller = userQueryOutboundPort.getSeller(before.getUserSub());

    // 6) 프로모션 대상 상품 정보 조회
    ProductSalesSnapshot productSalesSnapshot =
        productQueryOutboundPort.getOnSalesSnapshot(before.getProductId());

    // 7) 관리자에게 프로모션 심사 요청 알림 발송
    notificationCommandOutboundPort.sendPromotionDraft(
        SendPromotionDraftCommand.of(
            adminIdentitySnapshot.getSub(),
            after.getId(),
            productSalesSnapshot.getId(),
            productSalesSnapshot.getName(),
            seller.getNickname()));

    // 8) 결제 완료 처리된 프로모션 응답 생성
    return PatchPromotionResponse.from(after);
  }

  @Override
  public PatchPromotionResponse reject(RejectPromotionRequest request) {
    // 1) 요청자가 관리자 권한을 가진 사용자인지 검증
    userQueryOutboundPort.validAdminRole(request.getSub());

    // 2) 거절 대상 프로모션 조회
    Promotion before = queryService.getById(request.getId());

    // 3) 프로모션 거절 가능 여부 검증
    policies.validateReject(before.getStatus(), request.getCancelReason());

    // 4) 프로모션 거절 처리
    Promotion after = commandService.patch(
        PatchPromotionCommand.reject(request, before));

    // 5) 거절 처리된 프로모션 응답 생성
    return PatchPromotionResponse.from(after);
  }

  @Override
  public PatchPromotionResponse apply(ApplyPromotionRequest request) {
    // 1) 요청자가 관리자 권한을 가진 사용자인지 검증
    userQueryOutboundPort.validAdminRole(request.getSub());

    // 2) 승인 대상 프로모션 조회
    Promotion before = queryService.getById(request.getId());

    // 3) 프로모션 승인 가능 여부 검증
    policies.validateApply(before.getStatus(), null);

    // 4) 프로모션 승인 처리
    Promotion after = commandService.patch(
        PatchPromotionCommand.apply(request, before));

    // 5) 승인 처리된 프로모션 응답 생성
    return PatchPromotionResponse.from(after);
  }

  @Override
  public GetPromotionListResponse getPromotionList(GetPromotionListRequest request) {
    // 1) 조회 대상 상품의 판매 가능 여부 확인
    productQueryOutboundPort.getOnSalesSnapshot(request.getProductId());

    // 2) 상품 기준 프로모션 목록 조회
    List<Promotion> promotionList =
        queryService.getList(GetPromotionListQuery.from(request));

    // 3) 프로모션 목록 응답 생성
    return GetPromotionListResponse.from(promotionList);
  }

  @Override
  public void softDeleteOrRestore(SoftDeleteOrRestorePromotionRequest request) {
    // 1) 요청자가 판매자 권한을 가진 사용자인지 검증
    userQueryOutboundPort.validateSellerOrThrow(request.getSub());

    // 2) 삭제/복원 대상 프로모션 조회
    Promotion before = queryService.getById(request.getId());

    // 3) 프로모션 삭제/복원 가능 여부 검증
    policies.validateSoftDeleteOrRestore(before.getDeletedAt(), request.isFlags());

    // 4) 삭제/복원 처리를 위한 Command 생성
    SoftDeleteOrRestorePromotionCommand command =
        SoftDeleteOrRestorePromotionCommand.from(request);

    // 5) 요청 플래그에 따라 복원 또는 삭제 처리
    if (request.isFlags()) commandService.restore(command);
    else commandService.softDelete(command);
  }
}