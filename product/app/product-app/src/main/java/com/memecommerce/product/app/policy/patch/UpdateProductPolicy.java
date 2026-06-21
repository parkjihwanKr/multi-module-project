package com.memecommerce.product.app.policy.patch;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.request.PatchProductRequest;
import com.memecommerce.product.port.usecase.request.PatchProductTagsRequest;
import com.memecommerce.user.contract.snapshot.UserIdentitySnapshot;

public interface UpdateProductPolicy {
  void validate(
      PatchProductRequest request,
      UserIdentitySnapshot userIdentitySnapshot,
      Product before);
  void validateTags(
      PatchProductTagsRequest request,
      UserIdentitySnapshot userIdentitySnapshot,
      Product before);
}
