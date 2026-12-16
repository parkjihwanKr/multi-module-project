package com.memecommerce.order.port.usecase.txn.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.domain.OrderAssert;
import java.time.Duration;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PrepareTxnCommand {

  public enum PrepareMode {
    NEW,
    REUSE,
    OVERWRITE
  }

  private final PrepareMode mode;
  private final String orderId;
  private final String idempotencyKey;
  private final String targetId;
  private final long quantity;
  private final String orderedSub;
  private final Duration holdTtl;
  private final Boolean useProfileShippingInfo;
  private final String recipientName;
  private final String recipientPhoneNumber;
  private final String recipientAddress;
  private final String shippingMemo;
  private final String prevOrderId;
  private final long prevQuantity;

  private final String expectedPrevIdempotencyKey;
  private final String itemOwnerSub;
  private final String itemOwnerNickname;

  @Builder
  private PrepareTxnCommand(
      PrepareMode mode,
      String orderId,
      String idempotencyKey,
      String targetId,
      long quantity,
      String orderedSub,
      Duration holdTtl,
      Boolean useProfileShippingInfo,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo,
      String prevOrderId,
      long prevQuantity,
      String expectedPrevIdempotencyKey,
      String itemOwnerSub,
      String itemOwnerNickname) {
    ValidationAssert.requireNonNull("mode", mode);
    ValidationAssert.requireNonBlank("targetId", targetId);
    OrderAssert.requirePositiveQuantity(quantity);
    ValidationAssert.requireNonBlank("orderedSub", orderedSub);

    if (mode != PrepareMode.REUSE) {
      ValidationAssert.requireNonNull("holdTtl", holdTtl);
      ValidationAssert.requireNonBlank("itemOwnerSub", itemOwnerSub);
      ValidationAssert.requireNonBlank("itemOwnerNickname", itemOwnerNickname);

      if (!Boolean.TRUE.equals(useProfileShippingInfo)) {
        ValidationAssert.requireNonBlank("recipientName", recipientName);
        ValidationAssert.requireNonBlank("recipientPhoneNumber", recipientPhoneNumber);
        ValidationAssert.requireNonBlank("recipientAddress", recipientAddress);
      }
    }

    switch (mode) {
      case NEW -> {
        ValidationAssert.requireNonBlank("orderId", orderId);
        OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
      }
      case REUSE -> {
        ValidationAssert.requireNonBlank("prevOrderId", prevOrderId);
        OrderAssert.requireIdempotencyKey("expectedPrevIdempotencyKey", expectedPrevIdempotencyKey);
      }
      case OVERWRITE -> {
        ValidationAssert.requireNonBlank("orderId", orderId);
        OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
        ValidationAssert.requireNonBlank("prevOrderId", prevOrderId);
        OrderAssert.requirePositiveQuantity(prevQuantity);
      }
    }

    this.mode = mode;
    this.orderId = orderId;
    this.idempotencyKey =
        idempotencyKey == null
            ? null
            : OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.targetId = targetId;
    this.quantity = OrderAssert.requirePositiveQuantity(quantity);
    this.orderedSub = orderedSub;
    this.holdTtl = holdTtl;

    this.useProfileShippingInfo = useProfileShippingInfo;
    this.recipientName = recipientName;
    this.recipientPhoneNumber = recipientPhoneNumber;
    this.recipientAddress = recipientAddress;
    this.shippingMemo = shippingMemo;

    this.prevOrderId = prevOrderId;
    this.prevQuantity = prevQuantity;
    this.expectedPrevIdempotencyKey =
        expectedPrevIdempotencyKey == null
            ? null
            : OrderAssert.requireIdempotencyKey(
                "expectedPrevIdempotencyKey", expectedPrevIdempotencyKey);
    this.itemOwnerNickname = itemOwnerNickname;
    this.itemOwnerSub = itemOwnerSub;
  }
}
