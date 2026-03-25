package com.memecommerce.order.app.policy;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.app.plan.CheckoutOrderPlan;
import com.memecommerce.order.app.plan.CheckoutOrderPlan.StockAction;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.usecase.general.request.CheckoutOrderRequest;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareTxnCommand.PrepareMode;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

public class CheckoutOrderPolicyImplV1 implements CheckoutOrderPolicyV1 {

  private static final Duration HOLD_TTL = Duration.ofMinutes(15);
  private static final String IDEM_PREFIX = "CHECK_OUT#";

  @Override
  public CheckoutOrderPlan plan(
      CheckoutOrderRequest request,
      ProductSnapshot productSnapshot,
      Optional<Order> existingOrderOpt,
      UserSnapshot userSnapshot
  ) {
    DomainAssert.requireNonNull("request", request);
    DomainAssert.requireNonNull("productSnapshot", productSnapshot);

    // 0) 기본 파라미터 검증(정책 관점)
    DomainAssert.requireNonBlank("orderedSub", request.getOrderedSub());
    DomainAssert.requireNonBlank("productId", request.getProductId());
    DomainAssert.requireNonBlank("idempotencyKey", request.getIdempotencyKey());
    if (request.getQuantity() <= 0L)
      throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);

    // 1) recipient 결정(정책 강제)
    RecipientFields recipient = resolveRecipient(request, userSnapshot);

    // 2) checkout idemKey: "CHECK_OUT#" prefix 보장
    String checkoutIdemKey = normalizeCheckoutIdemKey(request.getIdempotencyKey());

    // 3) 기존 주문 없음 => NEW
    if (existingOrderOpt.isEmpty()) {
      String newOrderId = newId();

      HoldInventoryReservationCommand reservationHoldCommand =
          HoldInventoryReservationCommand.of(
              newOrderId,
              newOrderId,
              request.getProductId(),
              request.getQuantity(),
              HOLD_TTL,
              request.getOrderedSub(),
              checkoutIdemKey
          );

      DraftPrepareCommand orderDraftPrepareCommand =
          DraftPrepareCommand.of(
              newOrderId,
              newOrderId,
              checkoutIdemKey,
              request.getOrderedSub(),
              request.getProductId(),
              request.getQuantity(),
              Long.parseLong(request.getTotalPrice().toString()),
              recipient.recipientName,
              recipient.recipientAddress,
              recipient.recipientPhoneNumber,
              recipient.shippingMemo
          );

      long delta = request.getQuantity(); // old=0 -> delta=+newQty

      return CheckoutOrderPlan.of(
          orderDraftPrepareCommand,
          reservationHoldCommand,
          StockAction.APPLY_DELTA,
          delta,
          PrepareMode.NEW,
          false
      );
    }

    // 4) 기존 주문 있음 => REUSE or OVERWRITE
    Order existing = existingOrderOpt.get();

    if (!request.isOverwriteExisting()) {
      // REUSE
      DraftPrepareCommand orderDraftPrepareCommand =
          DraftPrepareCommand.of(
              existing.getId(),
              existing.getId(),
              existing.getIdempotencyKey(), // 기존 키 유지 (정책: REUSE는 기존 주문을 그대로 재사용)
              request.getOrderedSub(),
              request.getProductId(),
              request.getQuantity(),
              Long.parseLong(request.getTotalPrice().toString()),
              recipient.recipientName,
              recipient.recipientAddress,
              recipient.recipientPhoneNumber,
              recipient.shippingMemo
          );

      return CheckoutOrderPlan.of(
          orderDraftPrepareCommand,
          null,                 // REUSE는 hold/release 불필요
          StockAction.NONE,      // 재고 변경 없음
          0L,
          PrepareMode.REUSE,
          true
      );
    }

    // OVERWRITE
    String newOrderId = newId();

    long oldQty = existing.getQuantity();
    long newQty = request.getQuantity();
    long delta = newQty - oldQty;

    DraftPrepareCommand orderDraftPrepareCommand =
        DraftPrepareCommand.of(
            existing.getId(),      // prevOrderId
            newOrderId,            // currentOrderId
            checkoutIdemKey,       // OVERWRITE는 "이번 checkout 시도"를 idem으로 (클라 UUID 기반)
            request.getOrderedSub(),
            request.getProductId(),
            request.getQuantity(),
            Long.parseLong(request.getTotalPrice().toString()),
            recipient.recipientName,
            recipient.recipientAddress,
            recipient.recipientPhoneNumber,
            recipient.shippingMemo
        );

    HoldInventoryReservationCommand reservationHoldCommand =
        HoldInventoryReservationCommand.of(
            existing.getId(),   // prevOrderId
            newOrderId,         // currentOrderId
            request.getProductId(),
            request.getQuantity(),
            HOLD_TTL,
            request.getOrderedSub(),
            checkoutIdemKey
        );

    StockAction action = (delta == 0L) ? StockAction.NONE : StockAction.APPLY_DELTA;

    return CheckoutOrderPlan.of(
        orderDraftPrepareCommand,
        reservationHoldCommand,
        action,
        delta,
        PrepareMode.OVERWRITE,
        true
    );
  }

  private RecipientFields resolveRecipient(CheckoutOrderRequest request, UserSnapshot userSnapshot) {
    boolean useProfile = Boolean.TRUE.equals(request.getUseProfileShippingInfo());

    if (useProfile) {
      DomainAssert.requireNonNull("userSnapshot", userSnapshot);

      String name = userSnapshot.getName();
      String phone = userSnapshot.getPhoneNumber();
      String addr = userSnapshot.getAddress();

      // 프로필 사용이면 request recipient 필드가 “의미적으로” 들어오면 정책 위반
      if (request.getRecipientName() != null
          || request.getRecipientPhoneNumber() != null
          || request.getRecipientAddress() != null) {
        throw new OrderCustomException(OrderExceptionCode.NEED_TO_WRITE_RECIPIENT_FIELDS);
      }

      DomainAssert.requireNonBlank("recipientName(profile)", name);
      DomainAssert.requireNonBlank("recipientPhoneNumber(profile)", phone);
      DomainAssert.requireNonBlank("recipientAddress(profile)", addr);

      return new RecipientFields(true, name, phone, addr, request.getShippingMemo());
    }

    // request 생성자에서 이미 필수 검증되지만, 정책 레벨에서도 방어
    DomainAssert.requireNonBlank("recipientName", request.getRecipientName());
    DomainAssert.requireNonBlank("recipientPhoneNumber", request.getRecipientPhoneNumber());
    DomainAssert.requireNonBlank("recipientAddress", request.getRecipientAddress());

    return new RecipientFields(
        false,
        request.getRecipientName(),
        request.getRecipientPhoneNumber(),
        request.getRecipientAddress(),
        request.getShippingMemo()
    );
  }

  private static String normalizeCheckoutIdemKey(String raw) {
    String v = DomainAssert.requireNonBlank("idempotencyKey", raw);
    return v.startsWith(IDEM_PREFIX) ? v : (IDEM_PREFIX + v);
  }

  private static String newId() { return UUID.randomUUID().toString(); }

  private record RecipientFields(
      boolean useProfileShippingInfo,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo
  ) {}
}