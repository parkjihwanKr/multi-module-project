package com.memecommerce.order.port.usecase.txn.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.OrderType;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DraftPrepareCommand {
  // 二쇰Ц
  private final String prevOrderId;
  private final String currentOrderId;
  private final String idempotencyKey;
  private final String orderedSub;
  private final OrderType orderType;

  // ?곹뭹
  private final String productId;
  private final long quantity;
  private final long amount;
  private final String itemName;
  private final String itemCoverImageKey;
  private final String itemOwnerSub;
  private final String itemOwnerNickname;

  // ?섎졊???뺣낫
  private final String recipientName;
  private final String recipientAddress;
  private final String recipientPhoneNumber;
  private final String shippingMemo;

  @Builder
  private DraftPrepareCommand(
      String prevOrderId, String currentOrderId, String idempotencyKey,
      String orderedSub, OrderType orderType, String productId, long quantity, long amount,
      String itemName, String itemCoverImageKey, String itemOwnerSub, String itemOwnerNickname,
      String recipientName, String recipientAddress, String recipientPhoneNumber,
      String shippingMemo) {
    ValidationAssert.requireNonBlank("prevOrderId", prevOrderId);
    ValidationAssert.requireNonBlank("currentOrderId", currentOrderId);
    OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    ValidationAssert.requireNonNull("orderType", orderType);

    ValidationAssert.requireNonBlank("productId", productId);
    OrderAssert.requirePositiveQuantity(quantity);
    ValidationAssert.requirePositive("amount", amount);

    this.prevOrderId = prevOrderId;
    this.currentOrderId = currentOrderId;
    this.idempotencyKey = OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.orderedSub = orderedSub;
    this.orderType = orderType;

    this.productId = productId;
    this.quantity = OrderAssert.requirePositiveQuantity(quantity);
    this.amount = amount;
    this.itemName = itemName;
    this.itemCoverImageKey = itemCoverImageKey;
    this.itemOwnerSub = itemOwnerSub;
    this.itemOwnerNickname = itemOwnerNickname;

    this.recipientName = recipientName;
    this.recipientAddress = recipientAddress;
    this.recipientPhoneNumber = recipientPhoneNumber;
    this.shippingMemo = shippingMemo;
  }

  public static DraftPrepareCommand of(
      String prevOrderId, String currentOrderId, String idempotencyKey,
      String orderedSub, String productId, long amount, long quantity,
      String recipientName, String recipientAddress, String recipientPhoneNumber,
      String shippingMemo) {
    return of(
        prevOrderId,
        currentOrderId,
        idempotencyKey,
        orderedSub,
        OrderType.PRODUCT,
        productId,
        amount,
        quantity,
        null,
        null,
        null,
        null,
        recipientName,
        recipientAddress,
        recipientPhoneNumber,
        shippingMemo);
  }

  public static DraftPrepareCommand of(
      String prevOrderId, String currentOrderId, String idempotencyKey,
      String orderedSub, OrderType orderType, String productId, long amount, long quantity,
      String itemName, String itemCoverImageKey, String itemOwnerSub, String itemOwnerNickname,
      String recipientName, String recipientAddress, String recipientPhoneNumber,
      String shippingMemo) {
    return DraftPrepareCommand.builder()
        .prevOrderId(prevOrderId)
        .currentOrderId(currentOrderId)
        .idempotencyKey(idempotencyKey)
        .orderedSub(orderedSub)
        .orderType(orderType)
        .productId(productId)
        .amount(amount)
        .quantity(quantity)
        .itemName(itemName)
        .itemCoverImageKey(itemCoverImageKey)
        .itemOwnerSub(itemOwnerSub)
        .itemOwnerNickname(itemOwnerNickname)
        .recipientName(recipientName)
        .recipientAddress(recipientAddress)
        .recipientPhoneNumber(recipientPhoneNumber)
        .shippingMemo(shippingMemo)
        .build();
  }

  public static DraftPrepareCommand of(
      String prevOrderId, String currentOrderId, String idempotencyKey,
      String orderedSub, OrderType orderType, String productId, long amount, long quantity,
      String recipientName, String recipientAddress, String recipientPhoneNumber,
      String shippingMemo) {
    return of(
        prevOrderId,
        currentOrderId,
        idempotencyKey,
        orderedSub,
        orderType,
        productId,
        amount,
        quantity,
        null,
        null,
        null,
        null,
        recipientName,
        recipientAddress,
        recipientPhoneNumber,
        shippingMemo);
  }

  public boolean isOverwrite() {
    return prevOrderId != null
        && !prevOrderId.isBlank()
        && currentOrderId != null
        && !currentOrderId.isBlank()
        && !prevOrderId.equals(currentOrderId);
  }
}
