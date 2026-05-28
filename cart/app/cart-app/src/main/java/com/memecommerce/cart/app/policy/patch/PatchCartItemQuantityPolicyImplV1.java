package com.memecommerce.cart.app.policy.patch;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.port.usecase.request.PatchCartItemQuantityRequest;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;

public class PatchCartItemQuantityPolicyImplV1 implements PatchCartItemQuantityPolicy {
  @Override
  public void validate(
      PatchCartItemQuantityRequest request,
      UserIdentitySnapshot userIdentitySnapshot, Cart cart){
    // 1) 장바구니 사용자 검증
    if (!cart.getUserSub().equals(userIdentitySnapshot.getSub()))
      throw new CartCustomException(CartExceptionCode.CART_ITEM_OWNER_MISMATCH);

    // 2) 요청한 상품 수량과 현재 장바구니의 상품 수량이 같은 경우
    if (request.getQuantity() == cart.getQuantity())
      throw new CartCustomException(CartExceptionCode.PATCH_CART_ITEM_QUANTITY_SAME_AS_CURRENT);
  }
}
