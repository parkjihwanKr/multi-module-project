package com.memecommerce.cart.app.policy;

import com.memecommerce.cart.app.policy.create.CreateCartPolicy;
import com.memecommerce.cart.app.policy.delete.HardDeleteCartPolicy;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.CommerceCatalogSnapshot;
import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;
import com.memecommerce.cart.port.usecase.request.HardDeleteCartRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class CartPolicies {
  private final CreateCartPolicy create;
  private final HardDeleteCartPolicy hardDelete;

  public void validateCreate(CreateCartItemRequest request, CommerceCatalogSnapshot targetSnapshot) {
    create.validate(request, targetSnapshot);
  }

  public void validateHardDelete(
      HardDeleteCartRequest request,
      List<Cart> carts){
    hardDelete.validate(request, carts);
  }
}
