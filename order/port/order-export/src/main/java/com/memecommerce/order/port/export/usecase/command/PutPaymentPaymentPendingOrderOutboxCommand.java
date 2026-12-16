package com.memecommerce.order.port.export.usecase.command;

import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PutPaymentPaymentPendingOrderOutboxCommand {

  private final String orderId;
  private final String orderType;
  private final String targetType;
  private final String targetId;
  private final String orderedSub;
  private final String idempotencyKey;
  private final String nextStatus;
  private final Long amount;
  private final Long quantity;
  private final String currency;
  private final String itemName;
  private final String itemCoverImageKey;

  @Builder
  private PutPaymentPaymentPendingOrderOutboxCommand(
      String orderId,
      String orderType,
      String targetType,
      String targetId,
      String orderedSub,
      String idempotencyKey,
      String nextStatus,
      Long amount,
      Long quantity,
      String currency,
      String itemName,
      String itemCoverImageKey) {
    this.orderId = requireNonBlank("orderId", orderId);
    this.orderType = requireNonBlank("orderType", orderType);
    this.targetType = requireNonBlank("targetType", targetType);
    this.targetId = requireNonBlank("targetId", targetId);
    this.orderedSub = requireNonBlank("orderedSub", orderedSub);
    this.idempotencyKey = requireNonBlank("idempotencyKey", idempotencyKey);
    this.nextStatus = requireNonBlank("nextStatus", nextStatus);
    this.amount = requirePositive("amount", amount);
    this.quantity = quantity == null ? 1L : requirePositive("quantity", quantity);
    this.currency = currency == null || currency.isBlank() ? "KRW" : currency;
    this.itemName = itemName;
    this.itemCoverImageKey = itemCoverImageKey;
  }

  public static PutPaymentPaymentPendingOrderOutboxCommand of(
      String targetId, String orderedSub, String nextStatus, Long amount, String currency) {
    return of(
        "PROMOTION_REGISTRATION",
        "PROMOTION_REGISTRATION",
        targetId,
        orderedSub,
        nextStatus,
        amount,
        1L,
        currency,
        null,
        null);
  }

  public static PutPaymentPaymentPendingOrderOutboxCommand of(
      String orderType,
      String targetType,
      String targetId,
      String orderedSub,
      String nextStatus,
      Long amount,
      Long quantity,
      String currency,
      String itemName,
      String itemCoverImageKey) {
    String orderId = generateId();
    return PutPaymentPaymentPendingOrderOutboxCommand.builder()
        .orderId(orderId)
        .orderType(orderType)
        .targetType(targetType)
        .targetId(targetId)
        .orderedSub(orderedSub)
        .idempotencyKey("PAYMENT_PENDING#" + orderId)
        .nextStatus(nextStatus)
        .amount(amount)
        .quantity(quantity)
        .currency(currency)
        .itemName(itemName)
        .itemCoverImageKey(itemCoverImageKey)
        .build();
  }

  private static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value;
  }

  private static Long requirePositive(String fieldName, Long value) {
    if (value == null || value <= 0) {
      throw new IllegalArgumentException(fieldName + " must be positive");
    }
    return value;
  }

  private static String generateId() {
    return UUID.randomUUID().toString();
  }
}
