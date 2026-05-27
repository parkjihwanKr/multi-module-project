package com.memecommerce.cart.app.policy;

import com.memecommerce.cart.app.policy.create.CreateCartPolicy;
import com.memecommerce.cart.app.policy.patch.PatchCartPolicy;
import com.memecommerce.cart.app.support.CartTargetSnapshot;
import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class CartPolicies {
  private final CreateCartPolicy create;
  private final PatchCartPolicy patch;

  public void validateCreate(
      CreateCartItemRequest request, UserIdentitySnapshot userIdentitySnapshot,
      CartTargetSnapshot targetSnapshot){
    create.validate(request, userIdentitySnapshot, targetSnapshot);
  }

  public void validatePatch(){
    patch.validate();
  }
}
