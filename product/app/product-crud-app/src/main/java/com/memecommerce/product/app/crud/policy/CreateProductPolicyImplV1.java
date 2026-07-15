package com.memecommerce.product.app.crud.policy;

import com.memecommerce.product.contract.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateProductPolicyImplV1 {
  private final ProductContentPolicy contentPolicy;
  private static final String SELLER = "ROLE_SELLER";
  private static final String ADMIN = "ROLE_ADMIN";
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
