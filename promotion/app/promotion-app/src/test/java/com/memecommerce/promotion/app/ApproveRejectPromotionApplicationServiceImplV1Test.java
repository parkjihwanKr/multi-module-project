package com.memecommerce.promotion.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.contract.usecase.request.ApprovePromotionRequest;
import com.memecommerce.promotion.contract.usecase.request.ApproveRequesterPromotionFinalRequest;
import com.memecommerce.promotion.contract.usecase.response.PatchPromotionResponse;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionRejectReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class ApproveRejectPromotionApplicationServiceImplV1Test {

  @Test
  void approvesOnlyDraftSubmittedPromotionToPaymentPending() {
    AtomicReference<PatchPromotionCommand> command = new AtomicReference<>();
    Promotion before = promotion(PromotionStatus.DRAFT_SUBMITTED, "seller-1");
    ApprovePromotionApplicationServiceImplV1 service = new ApprovePromotionApplicationServiceImplV1(
        queryService(before), commandService(before, command), approvingPolicies());

    service.approve(ApprovePromotionRequest.of("admin-1", "ROLE_ADMIN", "promotion-1"));

    assertEquals(PromotionStatus.DRAFT_SUBMITTED, command.get().getExpectedStatus());
    assertEquals(PromotionStatus.PAYMENT_PENDING, command.get().getStatus());
  }

  @Test
  void approvalResponseAllowsPromotionWithoutCancelReason() {
    AtomicReference<PatchPromotionCommand> command = new AtomicReference<>();
    Promotion before = promotionWithoutCancelReason(PromotionStatus.DRAFT_SUBMITTED, "seller-1");
    ApprovePromotionApplicationServiceImplV1 service = new ApprovePromotionApplicationServiceImplV1(
        queryService(before), commandService(before, command), approvingPolicies());

    PatchPromotionResponse response = service.approve(
        ApprovePromotionRequest.of("admin-1", "ADMIN", "promotion-1"));

    assertEquals(PromotionStatus.DRAFT_SUBMITTED.getCode(), response.getStatus());
    assertEquals(null, response.getCancelReason());
  }

  @Test
  void rejectsNonAdminDraftReviewRequestBeforeCallingTheApplicationService() {
    assertThrows(IllegalArgumentException.class, () ->
        ApprovePromotionRequest.of(
            "seller-1", "SELLER", "promotion-1", false, "ADMIN_REJECTED"));
  }

  @Test
  void rejectsDraftSubmittedPromotionToDraftRejected() {
    AtomicReference<PatchPromotionCommand> command = new AtomicReference<>();
    Promotion before = promotion(PromotionStatus.DRAFT_SUBMITTED, "seller-1");
    ApprovePromotionApplicationServiceImplV1 service = new ApprovePromotionApplicationServiceImplV1(
        queryService(before), commandService(before, command), approvingPolicies());

    service.approve(ApprovePromotionRequest.of(
        "admin-1", "ADMIN", "promotion-1", false, "ADMIN_REJECTED"));

    assertEquals(PromotionStatus.DRAFT_SUBMITTED, command.get().getExpectedStatus());
    assertEquals(PromotionStatus.DRAFT_REJECTED, command.get().getStatus());
  }

  @Test
  void finalApprovalTransitionsRequesterApprovedPromotionToComingSoon() {
    PatchPromotionCommand command = PatchPromotionCommand.approveFinal(
        "promotion-1", promotion(PromotionStatus.REQUESTER_APPROVED, "seller-1"), true, null, null);

    assertEquals(PromotionStatus.REQUESTER_APPROVED, command.getExpectedStatus());
    assertEquals(PromotionStatus.REQUESTER_APPROVED, command.getPreviousStatus());
    assertEquals(PromotionStatus.COMING_SOON, command.getStatus());
  }

  @Test
  void finalRejectionTransitionsRequesterApprovedPromotionToImageRejected() {
    PatchPromotionCommand command = PatchPromotionCommand.approveFinal(
        "promotion-1", promotion(PromotionStatus.REQUESTER_APPROVED, "seller-1"), false,
        "ADMIN_IMAGE_POLICY_VIOLATION", "이미지 정책을 위반했습니다.");

    assertEquals(PromotionStatus.REQUESTER_APPROVED, command.getExpectedStatus());
    assertEquals(PromotionStatus.FINALS_ADMIN_REJECTED, command.getStatus());
    assertEquals(PromotionRejectReason.ADMIN_IMAGE_POLICY_VIOLATION, command.getRejectReason());
    assertEquals("이미지 정책을 위반했습니다.", command.getRejectReasonDetail());
  }

  @Test
  void requesterFinalApprovalTransitionsFinalsPendingPromotionToRequesterApproved() {
    AtomicReference<PatchPromotionCommand> command = new AtomicReference<>();
    Promotion before = promotion(PromotionStatus.FINALS_REQUESTER_PENDING, "seller-1");
    ApprovePromotionApplicationServiceImplV1 service = new ApprovePromotionApplicationServiceImplV1(
        queryService(before), commandService(before, command), approvingPolicies());

    service.approveRequesterFinal(ApproveRequesterPromotionFinalRequest.of(
        "seller-1", "SELLER", "promotion-1", true, null, null));

    assertEquals(PromotionStatus.FINALS_REQUESTER_PENDING, command.get().getExpectedStatus());
    assertEquals(PromotionStatus.REQUESTER_APPROVED, command.get().getStatus());
  }

  @Test
  void requesterFinalRejectionStoresRequesterReason() {
    PatchPromotionCommand command = PatchPromotionCommand.approveRequesterFinal(
        "promotion-1", promotion(PromotionStatus.FINALS_REQUESTER_PENDING, "seller-1"), false,
        "REQUESTER_IMAGE_NOT_APPROVED", "이미지 수정을 요청합니다.");

    assertEquals(PromotionStatus.FINALS_REQUESTER_REJECTED, command.getStatus());
    assertEquals(PromotionRejectReason.REQUESTER_IMAGE_NOT_APPROVED, command.getRejectReason());
  }

  private static PromotionPolicies approvingPolicies() {
    return proxy(PromotionPolicies.class, (proxy, method, args) -> null);
  }

  private static PromotionQueryServiceV1 queryService(Promotion promotion) {
    return proxy(PromotionQueryServiceV1.class,
        (proxy, method, args) -> "getById".equals(method.getName()) ? promotion : null);
  }

  private static PromotionCommandServiceV1 commandService(
      Promotion promotion, AtomicReference<PatchPromotionCommand> command) {
    return commandService(promotion, command, new AtomicBoolean());
  }

  private static PromotionCommandServiceV1 commandService(
      Promotion promotion, AtomicReference<PatchPromotionCommand> command, AtomicBoolean called) {
    return proxy(PromotionCommandServiceV1.class, (proxy, method, args) -> {
      if ("patch".equals(method.getName())) {
        called.set(true);
        command.set((PatchPromotionCommand) args[0]);
        return promotion;
      }
      return null;
    });
  }

  private static Promotion promotion(PromotionStatus status, String sub) {
    Instant now = Instant.parse("2026-09-01T00:00:00Z");
    return Promotion.builder().id("promotion-1").userSub(sub)
        .targetType(PromotionTargetType.PRODUCT).targetId("product-1")
        .type(PromotionType.MAIN_BANNER).status(status).previousStatus(PromotionStatus.DRAFT_SUBMITTED)
        .cancelReason(PromotionCancelReason.USER_REQUESTED).title("title").description("description")
        .promotionFee(BigDecimal.ONE).startAt(now).endAt(now.plusSeconds(3600))
        .createdAt(now).updatedAt(now).build();
  }

  private static Promotion promotionWithoutCancelReason(PromotionStatus status, String sub) {
    Instant now = Instant.parse("2026-09-01T00:00:00Z");
    return Promotion.builder().id("promotion-1").userSub(sub)
        .targetType(PromotionTargetType.PRODUCT).targetId("product-1")
        .type(PromotionType.MAIN_BANNER).status(status).previousStatus(PromotionStatus.DRAFT_SUBMITTED)
        .title("title").description("description").promotionFee(BigDecimal.ONE)
        .startAt(now).endAt(now.plusSeconds(3600))
        .createdAt(now).updatedAt(now).build();
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
    return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler);
  }
}
