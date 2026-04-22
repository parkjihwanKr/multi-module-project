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
import java.math.BigDecimal;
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
      UserSnapshot userSnapshot) {
    DomainAssert.requireNonNull("request", request);
    DomainAssert.requireNonNull("productSnapshot", productSnapshot);

    DomainAssert.requireNonBlank("orderedSub", request.getOrderedSub());
    DomainAssert.requireNonBlank("productId", request.getProductId());
    DomainAssert.requireNonBlank("idempotencyKey", request.getIdempotencyKey());
    if (request.getQuantity() <= 0L) {
      throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);
    }

    RecipientFields recipient = resolveRecipient(request, userSnapshot);
    String checkoutIdemKey = normalizeCheckoutIdemKey(request.getIdempotencyKey());
    long serverTotalPrice = calculateServerTotalPrice(productSnapshot, request.getQuantity());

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
              checkoutIdemKey);

      DraftPrepareCommand orderDraftPrepareCommand =
          DraftPrepareCommand.of(
              newOrderId,
              newOrderId,
              checkoutIdemKey,
              request.getOrderedSub(),
              request.getProductId(),
              serverTotalPrice,
              request.getQuantity(),
              recipient.recipientName,
              recipient.recipientAddress,
              recipient.recipientPhoneNumber,
              recipient.shippingMemo);

      return CheckoutOrderPlan.of(
          orderDraftPrepareCommand,
          reservationHoldCommand,
          StockAction.INCREASE_RESERVED,
          request.getQuantity(),
          PrepareMode.NEW,
          false);
    }

    Order existing = existingOrderOpt.get();

    if (!request.isOverwriteExisting()) {
      DraftPrepareCommand orderDraftPrepareCommand =
          DraftPrepareCommand.of(
              existing.getId(),
              existing.getId(),
              existing.getIdempotencyKey(),
              request.getOrderedSub(),
              request.getProductId(),
              serverTotalPrice,
              request.getQuantity(),
              recipient.recipientName,
              recipient.recipientAddress,
              recipient.recipientPhoneNumber,
              recipient.shippingMemo);

      HoldInventoryReservationCommand reservationHoldCommand =
          HoldInventoryReservationCommand.of(
              existing.getId(),
              existing.getId(),
              request.getProductId(),
              existing.getQuantity(),
              HOLD_TTL,
              request.getOrderedSub(),
              existing.getIdempotencyKey());

      return CheckoutOrderPlan.of(
          orderDraftPrepareCommand,
          reservationHoldCommand,
          StockAction.NONE,
          0L,
          PrepareMode.REUSE,
          true);
    }

    String newOrderId = newId();
    long oldQty = existing.getQuantity();
    long newQty = request.getQuantity();
    long delta = newQty - oldQty;

    DraftPrepareCommand orderDraftPrepareCommand =
        DraftPrepareCommand.of(
            existing.getId(),
            newOrderId,
            checkoutIdemKey,
            request.getOrderedSub(),
            request.getProductId(),
            serverTotalPrice,
            request.getQuantity(),
            recipient.recipientName,
            recipient.recipientAddress,
            recipient.recipientPhoneNumber,
            recipient.shippingMemo);

    HoldInventoryReservationCommand reservationHoldCommand =
        HoldInventoryReservationCommand.of(
            existing.getId(),
            newOrderId,
            request.getProductId(),
            request.getQuantity(),
            HOLD_TTL,
            request.getOrderedSub(),
            checkoutIdemKey);

    return CheckoutOrderPlan.of(
        orderDraftPrepareCommand,
        reservationHoldCommand,
        resolveStockAction(delta),
        Math.abs(delta),
        PrepareMode.OVERWRITE,
        true);
  }

  private RecipientFields resolveRecipient(CheckoutOrderRequest request, UserSnapshot userSnapshot) {
    boolean useProfile = Boolean.TRUE.equals(request.getUseProfileShippingInfo());

    if (useProfile) {
      DomainAssert.requireNonNull("userSnapshot", userSnapshot);

      String name = userSnapshot.getName();
      String phone = userSnapshot.getPhoneNumber();
      String addr = userSnapshot.getAddress();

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

    DomainAssert.requireNonBlank("recipientName", request.getRecipientName());
    DomainAssert.requireNonBlank("recipientPhoneNumber", request.getRecipientPhoneNumber());
    DomainAssert.requireNonBlank("recipientAddress", request.getRecipientAddress());

    return new RecipientFields(
        false,
        request.getRecipientName(),
        request.getRecipientPhoneNumber(),
        request.getRecipientAddress(),
        request.getShippingMemo());
  }

  private static String normalizeCheckoutIdemKey(String raw) {
    String v = DomainAssert.requireNonBlank("idempotencyKey", raw);
    return v.startsWith(IDEM_PREFIX) ? v : (IDEM_PREFIX + v);
  }

  private static long calculateServerTotalPrice(ProductSnapshot productSnapshot, long quantity) {
    BigDecimal price =
        DomainAssert.requireNonNull("productSnapshot.price", productSnapshot.getPrice());
    return price.multiply(BigDecimal.valueOf(quantity)).longValueExact();
  }

  private static StockAction resolveStockAction(long delta) {
    if (delta > 0L) {
      return StockAction.INCREASE_RESERVED;
    }
    if (delta < 0L) {
      return StockAction.DECREASE_RESERVED;
    }
    return StockAction.NONE;
  }

  private static String newId() {
    return UUID.randomUUID().toString();
  }

  private record RecipientFields(
      boolean useProfileShippingInfo,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo) {}
}
