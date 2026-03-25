package com.memecommerce.order.port.usecase.general.request;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.common.domain.DomainStrings;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CheckoutOrderRequest {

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
  private CheckoutOrderRequest(
      String orderedSub, String idempotencyKey, String productId,
      long quantity, BigDecimal totalPrice, boolean overwriteExisting,
      Boolean useProfileShippingInfo, String recipientName, String recipientPhoneNumber,
      String recipientAddress, String shippingMemo) {

    this.orderedSub = DomainAssert.requireNonBlank("orderedSub", orderedSub);
    this.idempotencyKey = DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.productId = DomainAssert.requireNonBlank("productId", productId);

    if (quantity <= 0L)
      throw new IllegalArgumentException("quantity는 1 이상이어야 합니다.");
    this.quantity = quantity;

    this.totalPrice = DomainAssert.requireNonNull("totalPrice", totalPrice);
    if (totalPrice.signum() < 0)
      throw new IllegalArgumentException("totalPrice는 0 이상이어야 합니다.");

    this.overwriteExisting = overwriteExisting;
    this.useProfileShippingInfo = useProfileShippingInfo;

    if (Boolean.TRUE.equals(useProfileShippingInfo)) {
      // 비워도 되지만, 들어온 값이 있으면 trim 정리
      this.recipientName = DomainStrings.trimToNull(recipientName);
      this.recipientPhoneNumber = DomainStrings.trimToNull(recipientPhoneNumber);
      this.recipientAddress = DomainStrings.trimToNull(recipientAddress);
    } else {
      // 필수
      this.recipientName = DomainAssert.requireNonBlank("recipientName", recipientName);
      this.recipientPhoneNumber = DomainAssert.requireNonBlank("recipientPhoneNumber", recipientPhoneNumber);
      this.recipientAddress = DomainAssert.requireNonBlank("recipientAddress", recipientAddress);
    }

    // shippingMemo는 옵션
    this.shippingMemo = DomainStrings.trimToNull(shippingMemo);
  }
}
