package com.memecommerce.order.port.usecase.checkout.request;

import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.domain.OrderAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateOrderFromCartRequest {
  private final String orderedSub;
  private final String idempotencyKey;
  private final List<String> cartItemIds;
  private final Boolean useProfileShippingInfo;
  private final String recipientName;
  private final String recipientPhoneNumber;
  private final String recipientAddress;
  private final String shippingMemo;

  @Builder
  private CreateOrderFromCartRequest(
      String orderedSub,
      String idempotencyKey,
      List<String> cartItemIds,
      Boolean useProfileShippingInfo,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo) {
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    this.idempotencyKey = OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.cartItemIds =
        List.copyOf(ValidationAssert.requireNonNull("cartItemIds", cartItemIds));
    if (this.cartItemIds.isEmpty()) {
      throw new CartCustomException(
          CartExceptionCode.REQUIRED_FIELD,
          "?λ컮援щ땲 ??ぉ ID 紐⑸줉? 鍮꾩뼱 ?덉쓣 ???놁뒿?덈떎.");
    }
    ValidationAssert.requireNoBlankElements("cartItemIds", this.cartItemIds);
    this.useProfileShippingInfo =
        ValidationAssert.requireNonNull("useProfileShippingInfo", useProfileShippingInfo);
    this.recipientName = recipientName;
    this.recipientPhoneNumber = recipientPhoneNumber;
    this.recipientAddress = recipientAddress;
    this.shippingMemo = shippingMemo;
  }

  public static CreateOrderFromCartRequest of(
      String orderedSub,
      String idempotencyKey,
      List<String> cartItemIds,
      Boolean useProfileShippingInfo,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo) {
    return CreateOrderFromCartRequest.builder()
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .cartItemIds(cartItemIds)
        .useProfileShippingInfo(useProfileShippingInfo)
        .recipientName(recipientName)
        .recipientPhoneNumber(recipientPhoneNumber)
        .recipientAddress(recipientAddress)
        .shippingMemo(shippingMemo)
        .build();
  }
}
