package com.memecommerce.order.app.policy.prepare;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan.InventoryAction;
import com.memecommerce.order.app.support.ItemTargetSnapshot;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareTxnCommand.PrepareMode;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/** 以鍮??붿껌??寃利앺븯怨??좉퇋/?ъ궗????뼱?곌린 怨꾪쉷?쇰줈 ??대궦?? */
public class PrepareOrderPolicyImplV1 implements PrepareOrderPolicyV1 {
  private static final Duration HOLD_TTL = Duration.ofMinutes(15);

  @Override
  public PrepareOrderPlan plan(
      PrepareOrderRequest request,
      ItemTargetSnapshot snapshot,
      Optional<Order> existingOrderOpt,
      UserSnapshot userSnapshot) {
    DomainAssert.requireNonNull("request", request);
    DomainAssert.requireNonNull("snapshot", snapshot);

    DomainAssert.requireNonBlank("orderedSub", request.getOrderedSub());
    DomainAssert.requireNonBlank("targetId", request.getTargetId());
    DomainAssert.requireNonBlank("idempotencyKey", request.getIdempotencyKey());
    OrderAssert.assertPositiveQuantity(request.getQuantity());

    RecipientFields recipient = resolveRecipient(request, snapshot, userSnapshot);
    String prepareIdemKey = OrderAssert.normalizePrepareIdempotencyKey(request.getIdempotencyKey());
    long serverTotalPrice = calculateServerTotalPrice(snapshot, request.getQuantity());

    if (existingOrderOpt.isEmpty()) {
      String newOrderId = newId();
      HoldInventoryReservationCommand reservationHoldCommand =
          buildReservationCommand(
              snapshot, newOrderId, newOrderId, request.getQuantity(),
              request.getOrderedSub(), prepareIdemKey);

      DraftPrepareCommand orderDraftPrepareCommand =
          DraftPrepareCommand.of(
              newOrderId,
              newOrderId,
              prepareIdemKey,
              request.getOrderedSub(),
              snapshot.getTargetType(),
              request.getTargetId(),
              serverTotalPrice,
              request.getQuantity(),
              snapshot.getName(),
              snapshot.getCoverImageKey(),
              snapshot.getOwnerSub(),
              null,
              recipient.recipientName,
              recipient.recipientAddress,
              recipient.recipientPhoneNumber,
              recipient.shippingMemo);

      return PrepareOrderPlan.of(
          orderDraftPrepareCommand,
          reservationHoldCommand,
          snapshot.requiresInventoryReservation() ? InventoryAction.INCREASE_RESERVED : InventoryAction.NONE,
          snapshot.requiresInventoryReservation() ? request.getQuantity() : 0L,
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
              snapshot.getTargetType(),
              request.getTargetId(),
              serverTotalPrice,
              request.getQuantity(),
              snapshot.getName(),
              snapshot.getCoverImageKey(),
              snapshot.getOwnerSub(),
              existing.getItemOwnerNickname(),
              recipient.recipientName,
              recipient.recipientAddress,
              recipient.recipientPhoneNumber,
              recipient.shippingMemo);

      HoldInventoryReservationCommand reservationHoldCommand =
          buildReservationCommand(
              snapshot, existing.getId(), existing.getId(), existing.getQuantity(),
              request.getOrderedSub(), existing.getIdempotencyKey());

      return PrepareOrderPlan.of(
          orderDraftPrepareCommand,
          reservationHoldCommand,
          InventoryAction.NONE,
          0L,
          PrepareMode.REUSE,
          true);
    }

    String newOrderId = newId();
    long delta = request.getQuantity() - existing.getQuantity();

    DraftPrepareCommand orderDraftPrepareCommand =
        DraftPrepareCommand.of(
            existing.getId(),
            newOrderId,
            prepareIdemKey,
            request.getOrderedSub(),
            snapshot.getTargetType(),
            request.getTargetId(),
            serverTotalPrice,
            request.getQuantity(),
            snapshot.getName(),
            snapshot.getCoverImageKey(),
            snapshot.getOwnerSub(),
            existing.getItemOwnerNickname(),
            recipient.recipientName,
            recipient.recipientAddress,
            recipient.recipientPhoneNumber,
            recipient.shippingMemo);

    HoldInventoryReservationCommand reservationHoldCommand =
        buildReservationCommand(
            snapshot, existing.getId(), newOrderId, request.getQuantity(),
            request.getOrderedSub(), prepareIdemKey);

    return PrepareOrderPlan.of(
        orderDraftPrepareCommand,
        reservationHoldCommand,
        snapshot.requiresInventoryReservation() ? resolveInventoryAction(delta) : InventoryAction.NONE,
        snapshot.requiresInventoryReservation() ? Math.abs(delta) : 0L,
        PrepareMode.OVERWRITE,
        true);
  }

  private RecipientFields resolveRecipient(
      PrepareOrderRequest request, ItemTargetSnapshot snapshot, UserSnapshot userSnapshot) {
    if (!snapshot.requiresShippingInfo()) {
      return new RecipientFields(false, "", "", "", request.getShippingMemo());
    }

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

  private static long calculateServerTotalPrice(ItemTargetSnapshot snapshot, long quantity) {
    BigDecimal price = DomainAssert.requireNonNull("targetSnapshot.price", snapshot.getPrice());
    return price.multiply(BigDecimal.valueOf(quantity)).longValueExact();
  }

  private static HoldInventoryReservationCommand buildReservationCommand(
      ItemTargetSnapshot snapshot,
      String reservationId,
      String orderId,
      long quantity,
      String orderedSub,
      String idempotencyKey) {
    if (!snapshot.requiresInventoryReservation()) {
      return null;
    }

    return HoldInventoryReservationCommand.of(
        reservationId,
        orderId,
        snapshot.getTargetId(),
        quantity,
        HOLD_TTL,
        orderedSub,
        idempotencyKey);
  }

  private static InventoryAction resolveInventoryAction(long delta) {
    if (delta > 0L) {
      return InventoryAction.INCREASE_RESERVED;
    }
    if (delta < 0L) {
      return InventoryAction.DECREASE_RESERVED;
    }
    return InventoryAction.NONE;
  }

  private static String newId() {
    return UUID.randomUUID().toString();
  }

  /** 以鍮?泥섎━?먯꽌 ?ъ슜???섏랬???뺣낫瑜??뺢퇋?뷀빐 ?대뒗?? */
  private record RecipientFields(
      boolean useProfileShippingInfo,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo) {}
}
