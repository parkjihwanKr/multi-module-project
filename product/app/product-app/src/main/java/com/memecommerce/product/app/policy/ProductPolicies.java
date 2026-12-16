package com.memecommerce.product.app.policy;

import com.memecommerce.product.contract.usecase.request.DeleteProductRequest;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.time.Instant;

public interface ProductPolicies {
  void validateDelete(
      DeleteProductRequest request,
      Instant now,
      UserIdentitySnapshot userIdentitySnapshot,
      Product product);

  void validateApprove(ProductStatus status);
}
