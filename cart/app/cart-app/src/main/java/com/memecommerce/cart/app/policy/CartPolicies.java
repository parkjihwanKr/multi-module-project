package com.memecommerce.cart.app.policy;

import com.memecommerce.cart.app.policy.create.CreateCartPolicy;
import com.memecommerce.cart.app.policy.delete.HardDeleteCartPolicy;
import com.memecommerce.cart.app.policy.patch.PatchCartItemQuantityPolicy;
import com.memecommerce.cart.app.support.CartTargetSnapshot;
import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;
import com.memecommerce.cart.port.usecase.request.HardDeleteCartRequest;
import com.memecommerce.cart.port.usecase.request.PatchCartItemQuantityRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class CartPolicies {
  private final CreateCartPolicy create;
  private final PatchCartItemQuantityPolicy patchItemQuantity;
  private final HardDeleteCartPolicy hardDelete;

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

  public void validateHardDelete(
      HardDeleteCartRequest request, UserIdentitySnapshot userIdentitySnapshot,
      List<Cart> carts){
    hardDelete.validate(request, userIdentitySnapshot, carts);
  }
}
