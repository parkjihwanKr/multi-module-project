package com.memecommerce.promotion.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.memecommerce.promotion.contract.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.domain.entity.Promotion;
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

class PatchPromotionApplicationServiceImplV1Test {

  @Test
  void patchesDraftSubmittedPromotionWithoutChangingStatusOrCancelReason() {
    AtomicReference<PatchPromotionCommand> captured = new AtomicReference<>();
    PatchPromotionApplicationServiceImplV1 service = service(
        promotion(PromotionStatus.DRAFT_SUBMITTED), captured, new AtomicBoolean());

    var response = service.patch(request("수정된 프로모션"));

    assertEquals("수정된 프로모션", captured.get().getTitle());
    assertEquals("promotion-1", captured.get().getId());
    assertNull(captured.get().getStatus());
    assertNull(captured.get().getCancelReason());
    assertEquals("DRAFT_SUBMITTED", response.getStatus());
  }

  @Test
  void resubmitsDraftRejectedPromotionWhenPatched() {
    AtomicReference<PatchPromotionCommand> captured = new AtomicReference<>();
    PatchPromotionApplicationServiceImplV1 service = service(
        promotion(PromotionStatus.DRAFT_REJECTED), captured, new AtomicBoolean());

    var response = service.patch(request(PromotionStatus.DRAFT_REJECTED, "보완된 프로모션"));

    assertEquals(PromotionStatus.DRAFT_SUBMITTED, captured.get().getStatus());
    assertEquals(PromotionStatus.DRAFT_REJECTED, captured.get().getExpectedStatus());
    assertEquals(PromotionStatus.DRAFT_REJECTED, captured.get().getPreviousStatus());
    assertNull(captured.get().getCancelReason());
    assertEquals("ADMIN_REJECTED", response.getCancelReason());
  }

  @Test
  void rejectsPatchWhenPromotionIsNotDraftSubmittedOrDraftRejected() {
    AtomicBoolean patchCalled = new AtomicBoolean(false);
    PatchPromotionApplicationServiceImplV1 service = service(
        promotion(PromotionStatus.PAYMENT_PENDING), new AtomicReference<>(), patchCalled);

    assertThrows(PromotionCustomException.class, () -> service.patch(request("수정된 프로모션")));
    assertFalse(patchCalled.get());
  }

  @Test
  void resubmitsRequesterRejectedFinalAsFinalsPendingWhenPatched() {
    AtomicReference<PatchPromotionCommand> captured = new AtomicReference<>();
    PatchPromotionApplicationServiceImplV1 service = service(
        promotion(PromotionStatus.FINALS_REQUESTER_REJECTED), captured, new AtomicBoolean());

    service.patch(request(PromotionStatus.FINALS_REQUESTER_REJECTED, "수정된 최종안"));

    assertEquals(PromotionStatus.FINALS_PENDING, captured.get().getStatus());
    assertEquals(PromotionStatus.FINALS_REQUESTER_REJECTED, captured.get().getExpectedStatus());
    assertEquals(PromotionStatus.FINALS_REQUESTER_REJECTED, captured.get().getPreviousStatus());
  }

  @Test
  void resubmitsAdminRejectedFinalAsFinalsPendingWhenPatched() {
    AtomicReference<PatchPromotionCommand> captured = new AtomicReference<>();
    PatchPromotionApplicationServiceImplV1 service = service(
        promotion(PromotionStatus.FINALS_ADMIN_REJECTED), captured, new AtomicBoolean());

    service.patch(request(PromotionStatus.FINALS_ADMIN_REJECTED, "수정된 최종안"));

    assertEquals(PromotionStatus.FINALS_PENDING, captured.get().getStatus());
    assertEquals(PromotionStatus.FINALS_ADMIN_REJECTED, captured.get().getExpectedStatus());
    assertEquals(PromotionStatus.FINALS_ADMIN_REJECTED, captured.get().getPreviousStatus());
  }

  @Test
  void rejectsPatchWhenRequestStatusDoesNotMatchCurrentPromotionStatus() {
    AtomicBoolean patchCalled = new AtomicBoolean(false);
    PatchPromotionApplicationServiceImplV1 service = service(
        promotion(PromotionStatus.DRAFT_SUBMITTED), new AtomicReference<>(), patchCalled);

    assertThrows(PromotionCustomException.class,
        () -> service.patch(request(PromotionStatus.DRAFT_REJECTED, "수정된 프로모션")));
    assertFalse(patchCalled.get());
  }

  private static PatchPromotionApplicationServiceImplV1 service(
      Promotion promotion,
      AtomicReference<PatchPromotionCommand> captured,
      AtomicBoolean patchCalled) {
    PromotionQueryServiceV1 queryService = proxy(PromotionQueryServiceV1.class,
        (proxy, method, args) -> "getById".equals(method.getName()) ? promotion : null);
    PromotionCommandServiceV1 commandService = proxy(PromotionCommandServiceV1.class,
        (proxy, method, args) -> {
          if ("patch".equals(method.getName())) {
            patchCalled.set(true);
            captured.set((PatchPromotionCommand) args[0]);
            return promotion;
          }
          return null;
        });
    return new PatchPromotionApplicationServiceImplV1(queryService, commandService);
  }

  private static PatchPromotionRequest request(String title) {
    return request(PromotionStatus.DRAFT_SUBMITTED, title);
  }

  private static PatchPromotionRequest request(PromotionStatus status, String title) {
    return PatchPromotionRequest.of(
        "seller-1", "promotion-1", status.getCode(), title, null, null, null, null);
  }

  private static Promotion promotion(PromotionStatus status) {
    Instant now = Instant.parse("2026-09-01T00:00:00Z");
    return Promotion.builder()
        .id("promotion-1")
        .targetType(PromotionTargetType.EMOJI)
        .targetId("emoji-1")
        .userSub("seller-1")
        .type(PromotionType.MAIN_BANNER)
        .status(status)
        .cancelReason(PromotionStatus.DRAFT_REJECTED == status
            ? com.memecommerce.promotion.domain.entity.PromotionCancelReason.ADMIN_REJECTED
            : null)
        .title("기존 프로모션")
        .description("설명")
        .promotionFee(BigDecimal.valueOf(70_000L))
        .startAt(Instant.parse("2026-09-20T15:00:00Z"))
        .endAt(Instant.parse("2026-09-27T14:59:00Z"))
        .createdAt(now)
        .updatedAt(now)
        .build();
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
    return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler);
  }
}
