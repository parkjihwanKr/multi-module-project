package com.memecommerce.cart.app.policy.delete;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.port.usecase.request.HardDeleteCartRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.util.List;

public class HardDeleteCartPolicyImplV1 implements HardDeleteCartPolicy {

  @Override
  public void validate(
      HardDeleteCartRequest request,
      UserIdentitySnapshot userIdentitySnapshot,
      List<Cart> carts) {
    if (request == null || userIdentitySnapshot == null || carts == null)
      throw new CartCustomException(CartExceptionCode.NOT_EXIST_VALIDATE_FILE);

    if (request.getItemIdList().size() != carts.size())
      throw new CartCustomException(CartExceptionCode.NOT_FOUND);

    boolean hasOtherOwner = carts.stream()
        .anyMatch(cart -> !userIdentitySnapshot.getSub().equals(cart.getUserSub()));
    if (hasOtherOwner)
      throw new CartCustomException(CartExceptionCode.CART_ITEM_OWNER_MISMATCH);
  }
}
