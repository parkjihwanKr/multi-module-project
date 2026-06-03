package com.memecommerce.order.app.policy.checkout;

import com.memecommerce.cart.domain.entity.CartItemType;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.port.usecase.snapshot.CartSnapshot;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.port.usecase.checkout.CheckoutRecipient;
import com.memecommerce.order.port.usecase.checkout.request.CreateOrderFromCartRequest;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import java.util.List;

public class OrderCheckoutPolicyImplV1 implements OrderCheckoutPolicyV1 {

  @Override
  public CheckoutRecipient validateCheckout(
      CreateOrderFromCartRequest request,
      UserSnapshot userSnapshot,
      List<CartSnapshot> cartSnapshots) {
    ValidationAssert.requireNonNull("request", request);
    ValidationAssert.requireNonNull("cartSnapshots", cartSnapshots);
    if (Boolean.TRUE.equals(request.getUseProfileShippingInfo())) {
      ValidationAssert.requireNonNull("userSnapshot", userSnapshot);
      return CheckoutRecipient.of(
          userSnapshot.getName(),
          userSnapshot.getPhoneNumber(),
          userSnapshot.getAddress(),
          request.getShippingMemo());
    }

    if (cartSnapshots.size() != request.getCartItemIds().size()) {
      throw new CartCustomException(
          CartExceptionCode.NOT_FOUND,
          "조회되지 않은 장바구니 항목이 있습니다.");
    }

    for (CartSnapshot cartSnapshot : cartSnapshots) {
      validateOwner(request, cartSnapshot);
      validateProductItem(cartSnapshot);
      validateQuantity(cartSnapshot);
    }

    return CheckoutRecipient.of(
        request.getRecipientName(),
        request.getRecipientPhoneNumber(),
        request.getRecipientAddress(),
        request.getShippingMemo());
  }

  private void validateOwner(CreateOrderFromCartRequest request, CartSnapshot cartSnapshot) {
    if (!request.getOrderedSub().equals(cartSnapshot.getUserSub())) {
      throw new CartCustomException(
          CartExceptionCode.CART_ITEM_OWNER_MISMATCH,
          "본인 장바구니 항목만 주문할 수 있습니다.");
    }
  }

  private void validateProductItem(CartSnapshot cartSnapshot) {
    CartItemType itemType;
    try {
      itemType = CartItemType.from(cartSnapshot.getItemType());
    } catch (CartCustomException e) {
      throw new CartCustomException(
          CartExceptionCode.UNSUPPORTED_CART_ITEM_TYPE,
          "상품 장바구니 항목만 주문할 수 있습니다.");
    }

    if (!itemType.isProduct()) {
      throw new CartCustomException(
          CartExceptionCode.UNSUPPORTED_CART_ITEM_TYPE,
          "상품 장바구니 항목만 주문할 수 있습니다.");
    }
  }

  private void validateQuantity(CartSnapshot cartSnapshot) {
    if (cartSnapshot.getQuantity() == null || cartSnapshot.getQuantity() <= 0L) {
      throw new CartCustomException(
          CartExceptionCode.REQUIRED_FIELD,
          "장바구니 상품 수량은 0보다 커야 합니다.");
    }
  }
}
