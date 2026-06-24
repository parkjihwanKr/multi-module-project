package com.memecommerce.product.app.policy.create;

import com.memecommerce.product.contract.usecase.request.CreateProductDraftRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public interface CreateProductPolicy {
  void validate(
      CreateProductDraftRequest request,
      UserIdentitySnapshot userIdentitySnapshot);
}
