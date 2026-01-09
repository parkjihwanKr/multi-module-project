package com.memecommerce.order.app.policy;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.usecase.command.PrepareOrderCommand;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.usecase.command.PrepareTxnCommand;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PrepareOrderPolicyImplV1 implements PrepareOrderPolicyV1 {

  private static final Duration REUSE_MIN_REMAINING = Duration.ofSeconds(30);
  private static final Duration HOLD_TTL = Duration.ofMinutes(15);

  private final InventoryReservationServiceV1 inventoryReservationService;

  @Override
  public PrepareOrderPlan plan(
      PrepareOrderCommand cmd, ProductSnapshot snapshot,
      Optional<Order> existingOrderOpt, UserSnapshot userSnapshot) {
    DomainAssert.requireNonNull("cmd", cmd);
    DomainAssert.requireNonNull("snapshot", snapshot);

    // 0) 기본 파라미터 검증(정책 관점)
    DomainAssert.requireNonBlank("orderedSub", cmd.getOrderedSub());
    DomainAssert.requireNonBlank("productId", cmd.getProductId());
    // quantity primitive type
    if (cmd.getQuantity() <= 0)
      throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);

    // 1) recipient 결정(정책 강제)
    RecipientFields recipient = resolveRecipient(cmd, userSnapshot);

    // 2) 중복이 없으면 NEW
    if (existingOrderOpt.isEmpty()) {
      PrepareTxnCommand txn = PrepareTxnCommand.builder()
          .mode(PrepareTxnCommand.PrepareMode.NEW)
          .orderId(newId())
          .idempotencyKey(newKey())
          .productId(snapshot.getId())
          .quantity(cmd.getQuantity())
          .orderedSub(cmd.getOrderedSub())
          .holdTtl(HOLD_TTL)

          // recipient (저장)
          .useProfileShippingInfo(recipient.useProfileShippingInfo())
          .recipientName(recipient.recipientName())
          .recipientPhoneNumber(recipient.recipientPhoneNumber())
          .recipientAddress(recipient.recipientAddress())
          .shippingMemo(recipient.shippingMemo())
          .build();

      return PrepareOrderPlan.from(txn, false);
    }

    // 3) 중복이면 REUSE or OVERWRITE
    Order existing = existingOrderOpt.get();

    // overwriteExisting=false => REUSE (쓰기 없음)
    if (!cmd.isOverwriteExisting()) {
      inventoryReservationService.assertReusableTtl(
          existing.getId(), existing.getProductId(), REUSE_MIN_REMAINING);

      PrepareTxnCommand txn = PrepareTxnCommand.builder()
          .mode(PrepareTxnCommand.PrepareMode.REUSE)
          .prevOrderId(existing.getId())
          .expectedPrevIdempotencyKey(existing.getIdempotencyKey())
          .productId(existing.getProductId())
          .quantity(existing.getQuantity())
          .orderedSub(existing.getOrderedSub())
          .build();

      return PrepareOrderPlan.from(txn, true);
    }

    // overwriteExisting=true => OVERWRITE (기존 해제/취소 + 신규 PREPARE 저장)
    PrepareTxnCommand txn = PrepareTxnCommand.builder()
        .mode(PrepareTxnCommand.PrepareMode.OVERWRITE)
        .orderId(newId())
        .idempotencyKey(newKey())
        .productId(snapshot.getId())
        .quantity(cmd.getQuantity())
        .orderedSub(cmd.getOrderedSub())
        .holdTtl(HOLD_TTL)

        .prevOrderId(existing.getId())
        .prevQuantity(existing.getQuantity())
        .expectedPrevIdempotencyKey(existing.getIdempotencyKey())

        // recipient (덮어쓴 새 PREPARE에 저장)
        .useProfileShippingInfo(recipient.useProfileShippingInfo())
        .recipientName(recipient.recipientName())
        .recipientPhoneNumber(recipient.recipientPhoneNumber())
        .recipientAddress(recipient.recipientAddress())
        .shippingMemo(recipient.shippingMemo())
        .build();

    return PrepareOrderPlan.from(txn, true);
  }

  /**
   * - useProfileShippingInfo==true => command에는 recipient가 "없어야" 하고, userSnapshot에서 가져옴
   * - useProfileShippingInfo==false => command에 recipient가 "있어야" 하고, 그대로 사용
   */
  private RecipientFields resolveRecipient(PrepareOrderCommand cmd, UserSnapshot userSnapshot) {
    boolean useProfile = Boolean.TRUE.equals(cmd.getUseProfileShippingInfo());

    if (useProfile) {
      DomainAssert.requireNonNull("userSnapshot", userSnapshot);

      String name = userSnapshot.getName();
      String phone = userSnapshot.getPhoneNumber();
      String addr = userSnapshot.getAddress();

      // 프로필 기반이면, command에는 없어야 한다(정책 강제)
      if (cmd.getRecipientName() != null
          || cmd.getRecipientPhoneNumber() != null
          || cmd.getRecipientAddress() != null)
        throw new OrderCustomException(OrderExceptionCode.NEED_TO_WRITE_RECIPIENT_FIELDS);

      DomainAssert.requireNonBlank("recipientName(profile)", name);
      DomainAssert.requireNonBlank("recipientPhoneNumber(profile)", phone);
      DomainAssert.requireNonBlank("recipientAddress(profile)", addr);

      return new RecipientFields(true, name, phone, addr, cmd.getShippingMemo());
    }

    // useProfile=false => command에 있어야 한다
    DomainAssert.requireNonBlank("recipientName", cmd.getRecipientName());
    DomainAssert.requireNonBlank("recipientPhoneNumber", cmd.getRecipientPhoneNumber());
    DomainAssert.requireNonBlank("recipientAddress", cmd.getRecipientAddress());

    return new RecipientFields(false,
        cmd.getRecipientName(),
        cmd.getRecipientPhoneNumber(),
        cmd.getRecipientAddress(),
        cmd.getShippingMemo());
  }

  private static String newId() { return UUID.randomUUID().toString(); }
  private static String newKey() { return UUID.randomUUID().toString(); }

  private record RecipientFields(
      boolean useProfileShippingInfo, String recipientName, String recipientPhoneNumber,
      String recipientAddress, String shippingMemo) {}
}
