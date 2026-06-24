package com.memecommerce.cart.app.policy.create;

import com.memecommerce.cart.app.support.CartTargetSnapshot;
import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public interface CreateCartPolicy {
  void validate(
      CreateCartItemRequest request, UserIdentitySnapshot userIdentitySnapshot,
      CartTargetSnapshot targetSnapshot);
}
