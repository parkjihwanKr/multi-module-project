package com.memecommerce.cart.app.policy.delete;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.port.usecase.request.HardDeleteCartRequest;
import com.memecommerce.user.contract.snapshot.UserIdentitySnapshot;
import java.util.List;

public interface HardDeleteCartPolicy {
  void validate(
      HardDeleteCartRequest request, UserIdentitySnapshot userIdentitySnapshot,
      List<Cart> carts);
}
