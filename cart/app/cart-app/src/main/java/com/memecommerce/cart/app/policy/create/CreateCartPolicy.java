package com.memecommerce.cart.app.policy.create;

import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.CommerceCatalogSnapshot;
import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;

public interface CreateCartPolicy {
  void validate(CreateCartItemRequest request, CommerceCatalogSnapshot targetSnapshot);
}
