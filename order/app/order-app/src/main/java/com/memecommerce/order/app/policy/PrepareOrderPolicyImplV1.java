package com.memecommerce.order.app.policy;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan.InventoryAction;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.usecase.general.command.PrepareOrderCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareTxnCommand.PrepareMode;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.usecase.command.InventoryReservationHoldCommand;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PrepareOrderPolicyImplV1 implements PrepareOrderPolicyV1 {
  private static final Duration HOLD_TTL = Duration.ofMinutes(15);

  @Override
  public PrepareOrderPlan plan(
      PrepareOrderCommand cmd,
      ProductSnapshot snapshot,
      Optional<Order> existingOrderOpt,
      UserSnapshot userSnapshot
  ) {
    DomainAssert.requireNonNull("cmd", cmd);
    DomainAssert.requireNonNull("snapshot", snapshot);

    // 0) 기본 파라미터 검증(정책 관점)
    DomainAssert.requireNonBlank("orderedSub", cmd.getOrderedSub());
    DomainAssert.requireNonBlank("productId", cmd.getProductId());
    if (cmd.getQuantity() <= 0)
      throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);

    // 1) recipient 결정(정책 강제)
    RecipientFields recipient = resolveRecipient(cmd, userSnapshot);

    // 2) 신규 주문 생성(중복 없음)
    String newOrderId = newId();
    String newIdempotencyKey = newKey();

    if (existingOrderOpt.isEmpty()) {
      InventoryReservationHoldCommand reservationHoldCommand =
          InventoryReservationHoldCommand.of(
              newOrderId,
              newOrderId,
              cmd.getProductId(),
              cmd.getQuantity(),
              HOLD_TTL,
              cmd.getOrderedSub(),
              newIdempotencyKey
          );

      DraftPrepareCommand orderDraftPrepareCommand =
          DraftPrepareCommand.of(
              newOrderId,
              newOrderId,
              newIdempotencyKey,
              cmd.getOrderedSub(),
              cmd.getProductId(),
              cmd.getQuantity(),
              Long.parseLong(cmd.getTotalPrice().toString()),
              recipient.recipientName,
              recipient.recipientAddress,
              recipient.recipientPhoneNumber,
              recipient.shippingMemo
          );

      long delta = cmd.getQuantity(); // old=0 -> delta=+newQty

      return PrepareOrderPlan.of(
          orderDraftPrepareCommand,
          reservationHoldCommand,
          InventoryAction.APPLY_DELTA,
          delta,
          PrepareMode.NEW,
          false
      );
    }

    // 3) 중복이면 REUSE or OVERWRITE
    Order existing = existingOrderOpt.get();

    if (!cmd.isOverwriteExisting()) {
      // REUSE
      DraftPrepareCommand orderDraftPrepareCommand =
          DraftPrepareCommand.of(
              existing.getId(),
              existing.getId(),
              existing.getIdempotencyKey(),
              cmd.getOrderedSub(),
              cmd.getProductId(),
              cmd.getQuantity(),
              Long.parseLong(cmd.getTotalPrice().toString()),
              recipient.recipientName,
              recipient.recipientAddress,
              recipient.recipientPhoneNumber,
              recipient.shippingMemo
          );

      return PrepareOrderPlan.of(
          orderDraftPrepareCommand,
          null,
          InventoryAction.NONE,
          0L,
          PrepareMode.REUSE,
          true
      );
    }

    // OVERWRITE
    long oldQty = existing.getQuantity();
    long newQty = cmd.getQuantity();
    long delta = newQty - oldQty;

    // order draft
    DraftPrepareCommand orderDraftPrepareCommand =
        DraftPrepareCommand.of(
            existing.getId(),         // prevOrderId
            newOrderId,               // currentOrderId
            existing.getIdempotencyKey(),
            cmd.getOrderedSub(),
            cmd.getProductId(),
            cmd.getQuantity(),
            Long.parseLong(cmd.getTotalPrice().toString()),
            recipient.recipientName,
            recipient.recipientAddress,
            recipient.recipientPhoneNumber,
            recipient.shippingMemo
        );

    // reservation hold (prev -> current)
    InventoryReservationHoldCommand reservationHoldCommand =
        InventoryReservationHoldCommand.of(
            existing.getId(),      // prevOrderId
            newOrderId,            // currentOrderId
            cmd.getProductId(),
            cmd.getQuantity(),
            HOLD_TTL,
            cmd.getOrderedSub(),
            newIdempotencyKey
        );

    InventoryAction action = (delta == 0L)
        ? InventoryAction.NONE
        : InventoryAction.APPLY_DELTA;

    return PrepareOrderPlan.of(
        orderDraftPrepareCommand,
        reservationHoldCommand,
        action,
        delta,
        PrepareMode.OVERWRITE,
        true
    );
  }

  private RecipientFields resolveRecipient(PrepareOrderCommand cmd, UserSnapshot userSnapshot) {
    boolean useProfile = Boolean.TRUE.equals(cmd.getUseProfileShippingInfo());

    if (useProfile) {
      DomainAssert.requireNonNull("userSnapshot", userSnapshot);

      String name = userSnapshot.getName();
      String phone = userSnapshot.getPhoneNumber();
      String addr = userSnapshot.getAddress();

      if (cmd.getRecipientName() != null
          || cmd.getRecipientPhoneNumber() != null
          || cmd.getRecipientAddress() != null) {
        throw new OrderCustomException(OrderExceptionCode.NEED_TO_WRITE_RECIPIENT_FIELDS);
      }

      DomainAssert.requireNonBlank("recipientName(profile)", name);
      DomainAssert.requireNonBlank("recipientPhoneNumber(profile)", phone);
      DomainAssert.requireNonBlank("recipientAddress(profile)", addr);

      return new RecipientFields(true, name, phone, addr, cmd.getShippingMemo());
    }

    DomainAssert.requireNonBlank("recipientName", cmd.getRecipientName());
    DomainAssert.requireNonBlank("recipientPhoneNumber", cmd.getRecipientPhoneNumber());
    DomainAssert.requireNonBlank("recipientAddress", cmd.getRecipientAddress());

    return new RecipientFields(
        false,
        cmd.getRecipientName(),
        cmd.getRecipientPhoneNumber(),
        cmd.getRecipientAddress(),
        cmd.getShippingMemo()
    );
  }

  private static String newId() { return UUID.randomUUID().toString(); }
  private static String newKey() { return UUID.randomUUID().toString(); }

  private record RecipientFields(
      boolean useProfileShippingInfo,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo
  ) {}
}
