package com.memecommerce.product.app.policy.create;

import com.memecommerce.product.app.policy.ProductContentPolicy;
import com.memecommerce.product.contract.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateProductPolicyImplV1 implements CreateProductPolicy {
  private final ProductContentPolicy contentPolicy;
  private static final String SELLER = "SELLER";
  private static final String ADMIN = "ADMIN";
  @Override
  public void validate(
      CreateProductDraftRequest request,
      UserIdentitySnapshot userIdentitySnapshot) {

    if (request == null || userIdentitySnapshot == null)
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_OBJECTS);

    if (!SELLER.equals(userIdentitySnapshot.getRole())
        && !ADMIN.equals(userIdentitySnapshot.getRole()))
      throw new ProductCustomException(ProductExceptionCode.CREATE_PRODUCT_FORBIDDEN);

    contentPolicy.validate(request.getName(), request.getDescription());

    if (!request.getUserSub().equals(userIdentitySnapshot.getSub()))
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
  }
}
