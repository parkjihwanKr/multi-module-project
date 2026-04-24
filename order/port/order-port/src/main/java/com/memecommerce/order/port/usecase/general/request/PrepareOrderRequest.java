package com.memecommerce.order.port.usecase.general.request;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.common.domain.DomainStrings;
import com.memecommerce.order.domain.OrderAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PrepareOrderRequest {
  private final String orderedSub;
  private final String idempotencyKey;
  private final String productId;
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
      String productId,
      long quantity,
      BigDecimal totalPrice,
      boolean overwriteExisting,
      Boolean useProfileShippingInfo,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo) {
    this.orderedSub = DomainAssert.requireNonBlank("orderedSub", orderedSub);
    this.idempotencyKey = OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.productId = DomainAssert.requireNonBlank("productId", productId);
    this.quantity = OrderAssert.requirePositiveQuantity(quantity);

    this.totalPrice = DomainAssert.requireNonNull("totalPrice", totalPrice);
    if (totalPrice.signum() < 0) {
      throw new IllegalArgumentException("totalPrice must be non-negative");
    }

    this.overwriteExisting = overwriteExisting;
    this.useProfileShippingInfo = useProfileShippingInfo;

    if (Boolean.TRUE.equals(useProfileShippingInfo)) {
      this.recipientName = DomainStrings.trimToNull(recipientName);
      this.recipientPhoneNumber = DomainStrings.trimToNull(recipientPhoneNumber);
      this.recipientAddress = DomainStrings.trimToNull(recipientAddress);
    } else {
      this.recipientName = DomainAssert.requireNonBlank("recipientName", recipientName);
      this.recipientPhoneNumber =
          DomainAssert.requireNonBlank("recipientPhoneNumber", recipientPhoneNumber);
      this.recipientAddress = DomainAssert.requireNonBlank("recipientAddress", recipientAddress);
    }

    this.shippingMemo = DomainStrings.trimToNull(shippingMemo);
  }

  public static PrepareOrderRequest of(
      String orderedSub,
      String idempotencyKey,
      String productId,
      long quantity,
      BigDecimal totalPrice,
      boolean overwriteExisting,
      Boolean useProfileShippingInfo,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo) {
    return new PrepareOrderRequest(
        orderedSub,
        idempotencyKey,
        productId,
        quantity,
        totalPrice,
        overwriteExisting,
        useProfileShippingInfo,
        recipientName,
        recipientPhoneNumber,
        recipientAddress,
        shippingMemo);
  }
}
