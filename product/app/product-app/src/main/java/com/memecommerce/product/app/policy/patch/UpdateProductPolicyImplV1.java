package com.memecommerce.product.app.policy.patch;

import com.memecommerce.product.app.policy.ProductContentPolicy;
import com.memecommerce.product.contract.usecase.request.PatchProductRequest;
import com.memecommerce.product.contract.usecase.request.PatchProductTagsRequest;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UpdateProductPolicyImplV1 implements UpdateProductPolicy {
  private final ProductContentPolicy contentPolicy;

  @Override
  public void validate(
      PatchProductRequest request,
      UserIdentitySnapshot userIdentitySnapshot,
      Product before) {
    if (request == null || userIdentitySnapshot == null || before == null)
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_OBJECTS);

    if (!before.getUserSub().equals(request.getUserSub()))
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);

    // SELLER 권한이 없어졌을 때, 수정 권한 삭제
    if (userIdentitySnapshot.getRole().equals("SELLER"))
      throw new ProductCustomException(ProductExceptionCode.PATCH_PRODUCT_FORBIDDEN);

    if (before.getStatus() != ProductStatus.REVIEW_PENDING)
      throw new ProductCustomException(ProductExceptionCode.NOT_ALLOW_UPDATE_STATUS);

    contentPolicy.validate(request.getName(), request.getDescription());
  }

  @Override
  public void validateTags(
      PatchProductTagsRequest request,
      UserIdentitySnapshot userIdentitySnapshot,
      Product before
  ) {
    if (request == null || userIdentitySnapshot == null || before == null) {
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_OBJECTS);
    }

    if (!before.getUserSub().equals(request.getSub())) {
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
    }

    // SELLER 권한이 없어졌을 때, 수정 권한 삭제
    if (!"SELLER".equals(userIdentitySnapshot.getRole())) {
      throw new ProductCustomException(ProductExceptionCode.PATCH_PRODUCT_FORBIDDEN);
    }

    if (before.getStatus() != ProductStatus.REVIEW_PENDING) {
      throw new ProductCustomException(ProductExceptionCode.NOT_ALLOW_UPDATE_STATUS);
    }
  }
}
