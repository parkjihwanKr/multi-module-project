package com.memecommerce.order.app.policy.checkout;

import com.memecommerce.cart.port.usecase.snapshot.CartSnapshot;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.contract.usecase.request.CreateOrderFromCartRequest;
import com.memecommerce.order.port.usecase.checkout.CheckoutRecipient;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.util.List;

public class OrderCheckoutPolicyImplV1 implements OrderCheckoutPolicyV1 {

  private static final String PRODUCT_ITEM_TYPE = "PRODUCT";

  @Override
  public CheckoutRecipient validateCheckout(
      CreateOrderFromCartRequest
          request,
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
      throw new IllegalArgumentException("조회되지 않은 장바구니 항목이 있습니다.");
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
      throw new IllegalArgumentException("본인 장바구니 항목만 주문할 수 있습니다.");
    }
  }

  private void validateProductItem(CartSnapshot cartSnapshot) {
    if (!PRODUCT_ITEM_TYPE.equalsIgnoreCase(cartSnapshot.getItemType())) {
      throw new IllegalArgumentException("상품 장바구니 항목만 주문할 수 있습니다.");
    }
  }

  private void validateQuantity(CartSnapshot cartSnapshot) {
    if (cartSnapshot.getQuantity() == null || cartSnapshot.getQuantity() <= 0L) {
      throw new IllegalArgumentException("장바구니 상품 수량은 0보다 커야 합니다.");
    }
  }
}
