package com.memecommerce.product.app.policy.softdelete;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.request.DeleteProductRequest;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.time.Instant;

public interface DeleteProductPolicy {
  void validate(
      DeleteProductRequest request,
      Instant now, UserIdentitySnapshot userIdentitySnapshot,
      Product product);
}
