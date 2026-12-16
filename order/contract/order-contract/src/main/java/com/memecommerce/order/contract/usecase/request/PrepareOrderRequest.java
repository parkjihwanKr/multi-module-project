package com.memecommerce.order.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.ProductInventoryKey;
import com.memecommerce.order.contract.support.OrderContractAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PrepareOrderRequest {
  private final String orderedSub;
  private final String idempotencyKey;
  private final String targetId;
  private final String targetItemColor;
  private final String targetItemSize;
  private final String targetType;
  private final long quantity;
  private final BigDecimal requestedUnitPrice;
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
      String targetItemColor,
      String targetItemSize,
      long quantity,
      BigDecimal requestedUnitPrice,
      boolean overwriteExisting,
      Boolean useProfileShippingInfo,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo) {
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    this.idempotencyKey =
        OrderContractAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);
    this.targetType = OrderContractAssert.normalizeType("targetType", targetType);
    this.targetItemColor = ProductInventoryKey.option(targetItemColor);
    this.targetItemSize = ProductInventoryKey.sizeOption(targetItemSize);
    ProductInventoryKey.of(targetId, this.targetItemColor, this.targetItemSize);
    if (!"PRODUCT".equals(this.targetType) && (targetItemColor != null || targetItemSize != null))
      throw new IllegalArgumentException("색상·사이즈는 실물 상품에만 지정할 수 있습니다.");
    this.quantity = OrderContractAssert.requirePositiveQuantity(quantity);

    this.requestedUnitPrice =
        ValidationAssert.requireNonNull("requestedUnitPrice", requestedUnitPrice);
    if (requestedUnitPrice.signum() < 0) {
      throw new IllegalArgumentException("requestedUnitPrice must be non-negative");
    }

    this.overwriteExisting = overwriteExisting;
    this.useProfileShippingInfo =
        ValidationAssert.requireNonNull("useProfileShippingInfo", useProfileShippingInfo);

    if (!"PRODUCT".equals(this.targetType)) {
      this.recipientName = OrderContractAssert.trimToNull(recipientName);
      this.recipientPhoneNumber = OrderContractAssert.trimToNull(recipientPhoneNumber);
      this.recipientAddress = OrderContractAssert.trimToNull(recipientAddress);
    } else if (Boolean.TRUE.equals(useProfileShippingInfo)) {
      this.recipientName = OrderContractAssert.trimToNull(recipientName);
      this.recipientPhoneNumber = OrderContractAssert.trimToNull(recipientPhoneNumber);
      this.recipientAddress = OrderContractAssert.trimToNull(recipientAddress);
    } else {
      this.recipientName = ValidationAssert.requireNonBlank("recipientName", recipientName);
      this.recipientPhoneNumber =
          ValidationAssert.requireNonBlank("recipientPhoneNumber", recipientPhoneNumber);
      this.recipientAddress =
          ValidationAssert.requireNonBlank("recipientAddress", recipientAddress);
    }

    this.shippingMemo = OrderContractAssert.trimToNull(shippingMemo);
  }

  public static PrepareOrderRequest of(
      String orderedSub,
      String idempotencyKey,
      String targetId,
      String targetType,
      long quantity,
      BigDecimal requestedUnitPrice,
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
        .requestedUnitPrice(requestedUnitPrice)
        .overwriteExisting(overwriteExisting)
        .useProfileShippingInfo(useProfileShippingInfo)
        .recipientName(recipientName)
        .recipientPhoneNumber(recipientPhoneNumber)
        .recipientAddress(recipientAddress)
        .shippingMemo(shippingMemo)
        .build();
  }
}
