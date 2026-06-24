package com.memecommerce.cart.app.policy.patch;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.port.usecase.request.PatchCartItemQuantityRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public interface PatchCartItemQuantityPolicy {
  void validate(
      PatchCartItemQuantityRequest request,
      UserIdentitySnapshot userIdentitySnapshot,
      Cart cart);
}
