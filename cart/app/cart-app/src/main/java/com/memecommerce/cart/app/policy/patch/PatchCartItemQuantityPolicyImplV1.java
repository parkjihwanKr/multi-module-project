package com.memecommerce.cart.app.policy.patch;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.port.usecase.request.PatchCartItemQuantityRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public class PatchCartItemQuantityPolicyImplV1 implements PatchCartItemQuantityPolicy {
  @Override
  public void validate(
      PatchCartItemQuantityRequest request,
      UserIdentitySnapshot userIdentitySnapshot,
      Cart cart) {
    if (request == null || userIdentitySnapshot == null || cart == null)
      throw new CartCustomException(CartExceptionCode.NOT_EXIST_VALIDATE_FILE);

    if (!cart.getUserSub().equals(userIdentitySnapshot.getSub()))
      throw new CartCustomException(CartExceptionCode.CART_ITEM_OWNER_MISMATCH);

    if (request.getQuantity() == cart.getQuantity())
      throw new CartCustomException(CartExceptionCode.PATCH_CART_ITEM_QUANTITY_SAME_AS_CURRENT);
  }
}
