package com.memecommerce.cart.app.policy;

import com.memecommerce.cart.app.policy.create.CreateCartPolicy;
import com.memecommerce.cart.app.policy.patch.PatchCartItemQuantityPolicy;
import com.memecommerce.cart.app.support.CartTargetSnapshot;
import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;
import com.memecommerce.cart.port.usecase.request.PatchCartItemQuantityRequest;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class CartPolicies {
  private final CreateCartPolicy create;
  private final PatchCartItemQuantityPolicy patchItemQuantity;

  public void validateCreate(
      CreateCartItemRequest request, UserIdentitySnapshot userIdentitySnapshot,
      CartTargetSnapshot targetSnapshot){
    create.validate(request, userIdentitySnapshot, targetSnapshot);
  }

  public void validatePatchItemQuantity(
      PatchCartItemQuantityRequest request,
      UserIdentitySnapshot userIdentitySnapshot,
      Cart cart){
    patchItemQuantity.validate(request, userIdentitySnapshot, cart);
  }
}
