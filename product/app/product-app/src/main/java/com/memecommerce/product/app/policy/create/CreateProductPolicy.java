package com.memecommerce.product.app.policy.create;

import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.user.contract.snapshot.UserIdentitySnapshot;

public interface CreateProductPolicy {
  void validate(
      CreateProductDraftRequest request,
      UserIdentitySnapshot userIdentitySnapshot);
}
