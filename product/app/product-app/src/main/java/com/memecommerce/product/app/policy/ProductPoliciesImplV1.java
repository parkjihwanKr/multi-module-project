package com.memecommerce.product.app.policy;

import com.memecommerce.product.app.policy.approve.ApproveRejectProductPolicyImplV1;
import com.memecommerce.product.app.policy.softdelete.DeleteProductPolicy;
import com.memecommerce.product.contract.usecase.request.DeleteProductRequest;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductPoliciesImplV1 implements ProductPolicies {
  private final DeleteProductPolicy delete;
  private final ApproveRejectProductPolicyImplV1 approveReject;

  @Override
  public void validateDelete(
      DeleteProductRequest request,
      Instant now,
      UserIdentitySnapshot userIdentitySnapshot,
      Product product) {
    delete.validate(request, now, userIdentitySnapshot, product);
  }

  @Override
  public void validateApprove(ProductStatus status) {
    approveReject.validate(status);
  }
}
