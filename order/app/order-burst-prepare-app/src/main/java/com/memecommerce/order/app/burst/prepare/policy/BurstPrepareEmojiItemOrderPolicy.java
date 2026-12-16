package com.memecommerce.order.app.burst.prepare.policy;

import com.memecommerce.order.app.burst.prepare.snapshot.BurstOrderTargetSnapshot;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.usecase.command.PrepareOrderLinesCommand;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class BurstPrepareEmojiItemOrderPolicy {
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

  public PrepareOrderLinesCommand planLineCommand(
      PrepareOrderLineRequest request,
      String orderId,
      List<PrepareOrderLineRequest.Item> items,
      List<BurstOrderTargetSnapshot> snapshots,
      UserSnapshot profile) {
    if (items.size() != 1 || !Set.of("EMOJI", "MEME_EMOJI").contains(items.get(0).getTargetType())
        || items.get(0).getQuantity() != 1L)
      throw OrderCustomException.invalidArgument("Burst 이모지 주문 정책은 이모지 아이템 한 종류를 1개만 준비할 수 있습니다.");
    if (items.size() != snapshots.size()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_NULL_SNAPSHOT);
    }
    List<PrepareOrderLinesCommand.Line> lines = new ArrayList<>(items.size());
    BigDecimal total = BigDecimal.ZERO;
    long totalQuantity = 0L;
    boolean requiresShipping = false;
    for (int index = 0; index < items.size(); index++) {
      PrepareOrderLineRequest.Item item = items.get(index);
      BurstOrderTargetSnapshot snapshot = snapshots.get(index);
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

  private void validateLineSnapshot(
      PrepareOrderLineRequest.Item item, BurstOrderTargetSnapshot snapshot) {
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

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
