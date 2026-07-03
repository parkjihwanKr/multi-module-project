package com.memecommerce.order.app.create.policy;

import com.memecommerce.cart.port.export.snapshot.CartSnapshot;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.contract.usecase.request.CreateOrderFromCartRequest;
import com.memecommerce.order.port.create.usecase.command.CheckoutRecipient;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.util.List;

public class CheckoutOrderPolicyImplV1 implements CheckoutOrderPolicyV1 {

  private static final String PRODUCT_ITEM_TYPE = "PRODUCT";
  private static final String EMOJI_ITEM_TYPE = "EMOJI";
  private static final String MEME_EMOJI_ITEM_TYPE = "MEME-EMOJI";
  private static final String MEME_EMOJI_ORDER_TYPE = "MEME_EMOJI";

  @Override
  public CheckoutRecipient validateCheckout(
      CreateOrderFromCartRequest request,
      UserSnapshot userSnapshot,
      List<CartSnapshot> cartSnapshots) {
    ValidationAssert.requireNonNull("request", request);
    ValidationAssert.requireNonNull("cartSnapshots", cartSnapshots);

    if (cartSnapshots.size() != request.getCartItemIds().size()) {
      throw new IllegalArgumentException("조회되지 않은 장바구니 항목이 있습니다.");
    }

    for (CartSnapshot cartSnapshot : cartSnapshots) {
      validateOwner(request, cartSnapshot);
      validateSupportedItem(cartSnapshot);
      validateQuantity(cartSnapshot);
    }

    if (Boolean.TRUE.equals(request.getUseProfileShippingInfo())) {
      ValidationAssert.requireNonNull("userSnapshot", userSnapshot);
      return CheckoutRecipient.of(
          userSnapshot.getName(),
          userSnapshot.getPhoneNumber(),
          userSnapshot.getAddress(),
          request.getShippingMemo());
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

  private void validateSupportedItem(CartSnapshot cartSnapshot) {
    String itemType = cartSnapshot.getItemType();
    if (!PRODUCT_ITEM_TYPE.equalsIgnoreCase(itemType)
        && !EMOJI_ITEM_TYPE.equalsIgnoreCase(itemType)
        && !MEME_EMOJI_ITEM_TYPE.equalsIgnoreCase(itemType)
        && !MEME_EMOJI_ORDER_TYPE.equalsIgnoreCase(itemType)) {
      throw new IllegalArgumentException("지원하지 않는 장바구니 아이템 타입입니다.");
    }
  }

  private void validateQuantity(CartSnapshot cartSnapshot) {
    if (cartSnapshot.getQuantity() == null || cartSnapshot.getQuantity() <= 0L) {
      throw new IllegalArgumentException("장바구니 상품 수량은 0보다 커야 합니다.");
    }
  }
}
