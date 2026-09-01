package com.memecommerce.order.app.prepare.policy;

import com.memecommerce.order.app.prepare.ItemTargetSnapshot;
import com.memecommerce.order.app.prepare.command.HoldInventoryReservationCommand;
import com.memecommerce.order.app.prepare.plan.PrepareOrderPlan;
import com.memecommerce.order.app.prepare.plan.PrepareOrderPlan.InventoryAction;
import com.memecommerce.order.app.prepare.plan.PrepareOrderPlan.PrepareMode;
import com.memecommerce.order.contract.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.service.prepare.usecase.command.DraftPrepareCommand;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

public class PrepareOrderPolicyImplV1 implements PrepareOrderPolicyV1 {
  private static final Duration HOLD_TTL = Duration.ofMinutes(15);

  @Override
  public PrepareOrderPlan plan(
      PrepareOrderRequest request,
      ItemTargetSnapshot snapshot,
      Optional<Order> existingOrderOpt,
      UserSnapshot userSnapshot) {
    OrderAssert.assertPositiveQuantity(request.getQuantity());

    RecipientFields recipient = resolveRecipient(request, snapshot, userSnapshot);
    String prepareIdemKey = OrderAssert.normalizePrepareIdempotencyKey(request.getIdempotencyKey());
    long serverUnitPrice = snapshot.getPrice().longValueExact();
    long serverTotalPrice = Math.multiplyExact(serverUnitPrice, request.getQuantity());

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
              serverUnitPrice,
              serverTotalPrice,
              request.getQuantity(),
              snapshot.getName(),
              snapshot.getDescription(),
              snapshot.getCoverImageKey(),
              snapshot.getOwnerSub(),
              snapshot.getOwnerNickname(),
              recipient.recipientName,
              recipient.recipientAddress,
              recipient.recipientPhoneNumber,
              recipient.shippingMemo);

      return PrepareOrderPlan.of(
          orderDraftPrepareCommand,
          reservationHoldCommand,
          snapshot.requiresInventoryReservation() ? InventoryAction.RESERVE : InventoryAction.NONE,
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
              serverUnitPrice,
              serverTotalPrice,
              request.getQuantity(),
              snapshot.getName(),
              snapshot.getDescription(),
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
            serverUnitPrice,
            serverTotalPrice,
            request.getQuantity(),
            snapshot.getName(),
            snapshot.getDescription(),
            snapshot.getCoverImageKey(),
            snapshot.getOwnerSub(),
            snapshot.getOwnerNickname(),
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
      if (userSnapshot == null) {
        throw new OrderCustomException(OrderExceptionCode.NOT_NULL_SNAPSHOT);
      }
      String name = userSnapshot.getName();
      String phone = userSnapshot.getPhoneNumber();
      String addr = userSnapshot.getAddress();

      if (request.getRecipientName() != null
          || request.getRecipientPhoneNumber() != null
          || request.getRecipientAddress() != null) {
        throw new OrderCustomException(OrderExceptionCode.NEED_TO_WRITE_RECIPIENT_FIELDS);
      }

      requireRecipientFields(name, phone, addr);

      return new RecipientFields(true, name, phone, addr, request.getShippingMemo());
    }

    requireRecipientFields(
        request.getRecipientName(), request.getRecipientPhoneNumber(), request.getRecipientAddress());

    return new RecipientFields(
        false,
        request.getRecipientName(),
        request.getRecipientPhoneNumber(),
        request.getRecipientAddress(),
        request.getShippingMemo());
  }

  private static void requireRecipientFields(String name, String phone, String address) {
    if (isBlank(name) || isBlank(phone) || isBlank(address)) {
      throw new OrderCustomException(OrderExceptionCode.NEED_TO_WRITE_RECIPIENT_FIELDS);
    }
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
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
      return InventoryAction.RESERVE;
    }
    if (delta < 0L) {
      return InventoryAction.RELEASE;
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
