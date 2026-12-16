package com.memecommerce.order.app.prepare.policy;

import com.memecommerce.order.app.prepare.ItemTargetSnapshot;
import com.memecommerce.order.app.prepare.command.HoldInventoryReservationCommand;
import com.memecommerce.order.app.prepare.plan.PrepareOrderPlan;
import com.memecommerce.order.app.prepare.plan.PrepareOrderPlan.InventoryAction;
import com.memecommerce.order.app.prepare.plan.PrepareOrderPlan.PrepareMode;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.contract.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.command.PrepareOrderLinesCommand;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.service.prepare.usecase.command.DraftPrepareCommand;
import com.memecommerce.promotion.port.export.snapshot.PromotionPaymentSnapshot;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
    if (snapshot.getTargetType() == OrderType.MEME_EMOJI_REGISTRATION
        && (!request.getOrderedSub().equals(snapshot.getOwnerSub())
            || request.getQuantity() != 1L)) {
      throw new OrderCustomException(OrderExceptionCode.INVALID_REGISTRATION_ORDER);
    }
    if (snapshot.getTargetType() == OrderType.PROMOTION_REGISTRATION
        && request.getQuantity() != 1L) {
      throw new OrderCustomException(OrderExceptionCode.INVALID_PROMOTION_ORDER);
    }

    RecipientFields recipient = resolveRecipient(request, snapshot, userSnapshot);
    String prepareIdemKey = OrderAssert.normalizePrepareIdempotencyKey(request.getIdempotencyKey());
    long serverUnitPrice = snapshot.getPrice().longValueExact();
    long serverTotalPrice = Math.multiplyExact(serverUnitPrice, request.getQuantity());

    if (existingOrderOpt.isEmpty()) {
      String newOrderId = newOrderId();
      HoldInventoryReservationCommand reservationHoldCommand =
          buildReservationCommand(
              snapshot,
              newOrderId,
              newOrderId,
              request.getQuantity(),
              request.getOrderedSub(),
              prepareIdemKey);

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
              snapshot,
              existing.getId(),
              existing.getId(),
              existing.getQuantity(),
              request.getOrderedSub(),
              existing.getIdempotencyKey());

      return PrepareOrderPlan.of(
          orderDraftPrepareCommand,
          reservationHoldCommand,
          InventoryAction.NONE,
          0L,
          PrepareMode.REUSE,
          true);
    }

    String newOrderId = newOrderId();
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
            snapshot,
            existing.getId(),
            newOrderId,
            request.getQuantity(),
            request.getOrderedSub(),
            prepareIdemKey);

    return PrepareOrderPlan.of(
        orderDraftPrepareCommand,
        reservationHoldCommand,
        snapshot.requiresInventoryReservation()
            ? resolveInventoryAction(delta)
            : InventoryAction.NONE,
        snapshot.requiresInventoryReservation() ? Math.abs(delta) : 0L,
        PrepareMode.OVERWRITE,
        true);
  }

  public List<PrepareOrderLineRequest.Item> mergeLineItems(PrepareOrderLineRequest request) {
    Map<String, PrepareOrderLineRequest.Item> merged = new LinkedHashMap<>();
    for (PrepareOrderLineRequest.Item item : request.getItems()) {
      String key = lineKey(item.getTargetType(), item.getInventoryId());
      PrepareOrderLineRequest.Item previous = merged.get(key);
      if (previous == null) {
        merged.put(key, item);
        continue;
      }
      if (previous.getCartItemId() != null || item.getCartItemId() != null) {
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }
      if (previous.getRequestedUnitPrice().compareTo(item.getRequestedUnitPrice()) != 0) {
        throw new OrderCustomException(OrderExceptionCode.LINE_PRICE_CONFLICT);
      }
      long quantity = addExact(previous.getQuantity(), item.getQuantity());
      if (!OrderType.PRODUCT.getCode().equals(item.getTargetType()) && quantity != 1L) {
        throw new OrderCustomException(OrderExceptionCode.INVALID_LINE_QUANTITY);
      }
      merged.put(
          key,
          PrepareOrderLineRequest.Item.of(
              item.getTargetId(),
              item.getTargetType(),
              quantity,
              item.getRequestedUnitPrice(),
              null,
              item.getTargetItemColor(),
              item.getTargetItemSize()));
    }
    return List.copyOf(merged.values());
  }

  public String lineOrderId(PrepareOrderLineRequest request) {
    return newLineOrderId(request.getOrderedSub(), request.getIdempotencyKey());
  }

  public void validateLineRetry(
      PrepareOrderLineRequest request, List<PrepareOrderLineRequest.Item> items, Order saved) {
    Map<String, PrepareOrderLineRequest.Item> byTarget = new LinkedHashMap<>();
    for (PrepareOrderLineRequest.Item item : items) {
      byTarget.put(lineKey(item.getTargetType(), item.getInventoryId()), item);
    }
    boolean same =
        Objects.equals(saved.getOrderedSub(), request.getOrderedSub())
            && Objects.equals(saved.getIdempotencyKey(), request.getIdempotencyKey())
            && saved.getLines().size() == byTarget.size()
            && saved.getLines().stream()
                .allMatch(
                    line -> {
                      PrepareOrderLineRequest.Item item =
                          byTarget.get(
                              lineKey(line.getTargetType().getCode(), line.getInventoryId()));
                      return item != null
                          && item.getQuantity() == line.getQuantity()
                          && Objects.equals(item.getCartItemId(), line.getCartItemId())
                          && item.getRequestedUnitPrice().compareTo(line.getUnitPrice()) == 0;
                    });
    if (!Boolean.TRUE.equals(request.getUseProfileShippingInfo())) {
      same &=
          Objects.equals(saved.getRecipientName(), request.getRecipientName())
              && Objects.equals(saved.getRecipientAddress(), request.getRecipientAddress())
              && Objects.equals(saved.getRecipientPhoneNumber(), request.getRecipientPhoneNumber());
    }
    same &= Objects.equals(saved.getShippingMemo(), request.getShippingMemo());
    if (!same) throw new OrderCustomException(OrderExceptionCode.CONFLICT);
  }

  public boolean requiresProfileShippingInfo(
      PrepareOrderLineRequest request, List<ItemTargetSnapshot> snapshots) {
    return Boolean.TRUE.equals(request.getUseProfileShippingInfo())
        && snapshots.stream().anyMatch(ItemTargetSnapshot::requiresShippingInfo);
  }

  public boolean requiresProfileShippingInfo(
      PrepareOrderRequest request, ItemTargetSnapshot snapshot) {
    return Boolean.TRUE.equals(request.getUseProfileShippingInfo())
        && snapshot.requiresShippingInfo();
  }

  public boolean isPromotionRegistration(PrepareOrderRequest request) {
    return OrderType.findByCodeOrName(request.getTargetType()).orElse(null)
        == OrderType.PROMOTION_REGISTRATION;
  }

  public PrepareOrderLinesCommand planLineCommand(
      PrepareOrderLineRequest request,
      String orderId,
      List<PrepareOrderLineRequest.Item> items,
      List<ItemTargetSnapshot> snapshots,
      UserSnapshot profile) {
    if (items.size() != snapshots.size()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_NULL_SNAPSHOT);
    }
    List<PrepareOrderLinesCommand.Line> lines = new ArrayList<>(items.size());
    BigDecimal total = BigDecimal.ZERO;
    long totalQuantity = 0L;
    boolean requiresShipping = false;
    for (int index = 0; index < items.size(); index++) {
      PrepareOrderLineRequest.Item item = items.get(index);
      ItemTargetSnapshot snapshot = snapshots.get(index);
      validateLineSnapshot(item, snapshot);
      BigDecimal lineTotal = snapshot.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
      requireLongAmount(lineTotal);
      boolean product = snapshot.requiresInventoryReservation();
      requiresShipping |= product;
      lines.add(
          PrepareOrderLinesCommand.Line.builder()
              .targetType(snapshot.getTargetType())
              .targetId(snapshot.getTargetId())
              .quantity(item.getQuantity())
              .unitPrice(snapshot.getPrice())
              .sellerId(snapshot.getOwnerSub())
              .totalPrice(lineTotal)
              .cartItemId(item.getCartItemId())
              .targetItemColor(item.getTargetItemColor())
              .targetItemSize(item.getTargetItemSize())
              .reservationId(product ? newReservationId(orderId, item.getInventoryId()) : null)
              .build());
      total = total.add(lineTotal);
      totalQuantity = addExact(totalQuantity, item.getQuantity());
    }
    requireLongAmount(total);
    String recipientName = profile == null ? request.getRecipientName() : profile.getName();
    String recipientPhone =
        profile == null ? request.getRecipientPhoneNumber() : profile.getPhoneNumber();
    String recipientAddress =
        profile == null ? request.getRecipientAddress() : profile.getAddress();
    if (requiresShipping
        && (isBlank(recipientName) || isBlank(recipientPhone) || isBlank(recipientAddress))) {
      throw new OrderCustomException(OrderExceptionCode.NEED_TO_WRITE_RECIPIENT_FIELDS);
    }
    return PrepareOrderLinesCommand.builder()
        .id(orderId)
        .totalPrice(total)
        .quantity(totalQuantity)
        .orderedSub(request.getOrderedSub())
        .idempotencyKey(request.getIdempotencyKey())
        .recipientName(recipientName)
        .recipientPhoneNumber(recipientPhone)
        .recipientAddress(recipientAddress)
        .shippingMemo(request.getShippingMemo())
        .lines(lines)
        .build();
  }

  public void validatePromotionPayment(
      PrepareOrderRequest request, PromotionPaymentSnapshot promotion) {
    if (!request.getOrderedSub().equals(promotion.ownerSub())
        || !"PAYMENT_PENDING".equals(promotion.status())
        || promotion.promotionFee() == null
        || promotion.promotionFee().signum() < 0) {
      throw new OrderCustomException(OrderExceptionCode.INVALID_PROMOTION_ORDER);
    }
  }

  private void validateLineSnapshot(
      PrepareOrderLineRequest.Item item, ItemTargetSnapshot snapshot) {
    if (snapshot == null) throw new OrderCustomException(OrderExceptionCode.NOT_NULL_SNAPSHOT);
    if (!"ON_SALE".equals(snapshot.getStatus())) {
      throw new OrderCustomException(OrderExceptionCode.ORDER_IS_NOT_ON_SALE);
    }
    if (!Objects.equals(snapshot.getTargetId(), item.getTargetId())
        || snapshot.getTargetType() == null
        || !snapshot.getTargetType().getCode().equals(item.getTargetType())
        || snapshot.getPrice() == null
        || snapshot.getPrice().signum() <= 0
        || snapshot.getPrice().compareTo(item.getRequestedUnitPrice()) != 0) {
      throw new OrderCustomException(OrderExceptionCode.LINE_ITEM_CHANGED);
    }
    requireLongAmount(snapshot.getPrice());
  }

  private static long addExact(long left, long right) {
    try {
      return Math.addExact(left, right);
    } catch (ArithmeticException overflow) {
      throw new OrderCustomException(OrderExceptionCode.LINE_AMOUNT_OUT_OF_RANGE);
    }
  }

  private static void requireLongAmount(BigDecimal amount) {
    try {
      amount.longValueExact();
    } catch (ArithmeticException overflow) {
      throw new OrderCustomException(OrderExceptionCode.LINE_AMOUNT_OUT_OF_RANGE);
    }
  }

  private static String lineKey(String targetType, String targetId) {
    return targetType + "#" + targetId;
  }

  private static String newLineOrderId(String orderedSub, String idempotencyKey) {
    return UUID.nameUUIDFromBytes(
            (orderedSub + ":" + idempotencyKey).getBytes(StandardCharsets.UTF_8))
        .toString();
  }

  private static String newReservationId(String orderId, String targetId) {
    return orderId + "#" + targetId;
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
        request.getRecipientName(),
        request.getRecipientPhoneNumber(),
        request.getRecipientAddress());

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

  private static String newOrderId() {
    return UUID.randomUUID().toString();
  }

  private record RecipientFields(
      boolean useProfileShippingInfo,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo) {}
}
