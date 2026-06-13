package com.memecommerce.order.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.domain.DomainStrings;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.OrderType;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PrepareOrderRequest {
  private final String orderedSub;
  private final String idempotencyKey;
  private final String targetId;
  private final OrderType targetType;
  private final long quantity;
  private final BigDecimal totalPrice;
  private final boolean overwriteExisting;
  private final Boolean useProfileShippingInfo;
  private final String recipientName;
  private final String recipientPhoneNumber;
  private final String recipientAddress;
  private final String shippingMemo;

  @Builder
  private PrepareOrderRequest(
      String orderedSub,
      String idempotencyKey,
      String targetId,
      String targetType,
      long quantity,
      BigDecimal totalPrice,
      boolean overwriteExisting,
      Boolean useProfileShippingInfo,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo) {
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    this.idempotencyKey = OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);
    this.targetType = OrderType.from(targetType);
    this.quantity = OrderAssert.requirePositiveQuantity(quantity);

    this.totalPrice = ValidationAssert.requireNonNull("totalPrice", totalPrice);
    if (totalPrice.signum() < 0) {
      throw new IllegalArgumentException("totalPrice must be non-negative");
    }

    this.overwriteExisting = overwriteExisting;
    this.useProfileShippingInfo = useProfileShippingInfo;

    if (this.targetType != OrderType.PRODUCT) {
      this.recipientName = DomainStrings.trimToNull(recipientName);
      this.recipientPhoneNumber = DomainStrings.trimToNull(recipientPhoneNumber);
      this.recipientAddress = DomainStrings.trimToNull(recipientAddress);
    } else if (Boolean.TRUE.equals(useProfileShippingInfo)) {
      this.recipientName = DomainStrings.trimToNull(recipientName);
      this.recipientPhoneNumber = DomainStrings.trimToNull(recipientPhoneNumber);
      this.recipientAddress = DomainStrings.trimToNull(recipientAddress);
    } else {
      this.recipientName = ValidationAssert.requireNonBlank("recipientName", recipientName);
      this.recipientPhoneNumber =
          ValidationAssert.requireNonBlank("recipientPhoneNumber", recipientPhoneNumber);
      this.recipientAddress = ValidationAssert.requireNonBlank("recipientAddress", recipientAddress);
    }

    this.shippingMemo = DomainStrings.trimToNull(shippingMemo);
  }

  public static PrepareOrderRequest of(
      String orderedSub,
      String idempotencyKey,
      String targetId,
      String targetType,
      long quantity,
      BigDecimal totalPrice,
      boolean overwriteExisting,
      Boolean useProfileShippingInfo,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo) {
    return PrepareOrderRequest.builder()
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .targetId(targetId)
        .targetType(targetType)
        .quantity(quantity)
        .totalPrice(totalPrice)
        .overwriteExisting(overwriteExisting)
        .useProfileShippingInfo(useProfileShippingInfo)
        .recipientName(recipientName)
        .recipientPhoneNumber(recipientPhoneNumber)
        .recipientAddress(recipientAddress)
        .shippingMemo(shippingMemo)
        .build();
  }
}
