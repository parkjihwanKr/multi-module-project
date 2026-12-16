package com.memecommerce.order.port.service.prepare.usecase.command;

import com.memecommerce.order.domain.entity.OrderType;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DraftPrepareCommand {
  private final String prevOrderId;
  private final String currentOrderId;
  private final String idempotencyKey;
  private final String orderedSub;
  private final OrderType orderType;

  private final String targetId;
  private final long quantity;
  private final long unitPrice;
  private final long totalPrice;
  private final String itemName;
  private final String itemDescription;
  private final String itemCoverImageKey;
  private final String itemOwnerSub;
  private final String itemOwnerNickname;
  private final String recipientName;
  private final String recipientAddress;
  private final String recipientPhoneNumber;
  private final String shippingMemo;

  @Builder
  private DraftPrepareCommand(
      String prevOrderId,
      String currentOrderId,
      String idempotencyKey,
      String orderedSub,
      OrderType orderType,
      String targetId,
      long quantity,
      long unitPrice,
      long totalPrice,
      String itemName,
      String itemDescription,
      String itemCoverImageKey,
      String itemOwnerSub,
      String itemOwnerNickname,
      String recipientName,
      String recipientAddress,
      String recipientPhoneNumber,
      String shippingMemo) {
    this.prevOrderId = prevOrderId;
    this.currentOrderId = currentOrderId;
    this.idempotencyKey = idempotencyKey;
    this.orderedSub = orderedSub;
    this.orderType = orderType;
    this.targetId = targetId;
    this.quantity = quantity;
    this.unitPrice = unitPrice;
    this.totalPrice = totalPrice;
    this.itemName = itemName;
    this.itemDescription = itemDescription;
    this.itemCoverImageKey = itemCoverImageKey;
    this.itemOwnerSub = itemOwnerSub;
    this.itemOwnerNickname = itemOwnerNickname;
    this.recipientName = recipientName;
    this.recipientAddress = recipientAddress;
    this.recipientPhoneNumber = recipientPhoneNumber;
    this.shippingMemo = shippingMemo;
  }

  public static DraftPrepareCommand of(
      String prevOrderId,
      String currentOrderId,
      String idempotencyKey,
      String orderedSub,
      String targetId,
      long unitPrice,
      long totalPrice,
      long quantity,
      String recipientName,
      String recipientAddress,
      String recipientPhoneNumber,
      String shippingMemo) {
    return of(
        prevOrderId,
        currentOrderId,
        idempotencyKey,
        orderedSub,
        OrderType.PRODUCT,
        targetId,
        unitPrice,
        totalPrice,
        quantity,
        null,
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
      String prevOrderId,
      String currentOrderId,
      String idempotencyKey,
      String orderedSub,
      OrderType orderType,
      String targetId,
      long unitPrice,
      long totalPrice,
      long quantity,
      String itemName,
      String itemDescription,
      String itemCoverImageKey,
      String itemOwnerSub,
      String itemOwnerNickname,
      String recipientName,
      String recipientAddress,
      String recipientPhoneNumber,
      String shippingMemo) {
    return DraftPrepareCommand.builder()
        .prevOrderId(prevOrderId)
        .currentOrderId(currentOrderId)
        .idempotencyKey(idempotencyKey)
        .orderedSub(orderedSub)
        .orderType(orderType)
        .targetId(targetId)
        .unitPrice(unitPrice)
        .totalPrice(totalPrice)
        .quantity(quantity)
        .itemName(itemName)
        .itemDescription(itemDescription)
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
      String prevOrderId,
      String currentOrderId,
      String idempotencyKey,
      String orderedSub,
      OrderType orderType,
      String targetId,
      long unitPrice,
      long totalPrice,
      long quantity,
      String recipientName,
      String recipientAddress,
      String recipientPhoneNumber,
      String shippingMemo) {
    return of(
        prevOrderId,
        currentOrderId,
        idempotencyKey,
        orderedSub,
        orderType,
        targetId,
        unitPrice,
        totalPrice,
        quantity,
        null,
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
