package com.memecommerce.product.app.crud.policy;

import com.memecommerce.product.contract.usecase.request.PatchProductRequest;
import com.memecommerce.product.contract.usecase.request.PatchProductTagsRequest;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.product.domain.policy.ProductOptionPolicy;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UpdateProductPolicyImplV1 {
  private final ProductContentPolicy contentPolicy;

  public void validate(
      PatchProductRequest request,
      UserIdentitySnapshot userIdentitySnapshot,
      Product before,
      boolean saleWindowOnlyUpdate) {
    if (request == null || userIdentitySnapshot == null || before == null)
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_OBJECTS);

    if (!before.getUserSub().equals(request.getUserSub()))
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);

    // SELLER 권한이 없어졌을 때, 수정 권한 삭제
    if (userIdentitySnapshot.getRole().equals("SELLER"))
      throw new ProductCustomException(ProductExceptionCode.PATCH_PRODUCT_FORBIDDEN);

    boolean updatableStatus =
        before.getStatus() == ProductStatus.REVIEW_PENDING
            || (saleWindowOnlyUpdate
                && (before.getStatus() == ProductStatus.ACTIVE
                    || before.getStatus() == ProductStatus.ON_SALE));
    if (!updatableStatus)
      throw new ProductCustomException(ProductExceptionCode.NOT_ALLOW_UPDATE_STATUS);

    String name = request.getName() == null ? before.getName() : request.getName();
    contentPolicy.validate(name, request.getDescription());
    if (request.getCategory() != null || request.getColor() != null || request.getSize() != null) {
      var category = request.getCategory() == null ? before.getCategory() : ProductCategory.from(request.getCategory());
      var colors = request.getColor() == null ? before.getColor().stream().map(ProductColor::getCode).toList() : request.getColor();
      var sizes = request.getSize() == null ? before.getSize().stream().map(ProductSize::getCode).toList() : request.getSize();
      // 기존 옵션을 그대로 유지하는 수정은 신규 정책으로 재분류하지 않는다.
      if (category == before.getCategory()
          && colors.equals(before.getColor().stream().map(ProductColor::getCode).toList())
          && sizes.equals(before.getSize().stream().map(ProductSize::getCode).toList())) return;
      var options = ProductOptionPolicy.forCategory(category).normalize(colors, sizes);
      if (!options.colors().equals(colors) || !options.sizes().equals(sizes))
        throw ProductCustomException.invalidArgument("색상·사이즈 미사용은 DEFAULT/ONE_SIZE 기본 옵션으로 지정해 주세요.");
    }
  }

  public void validateTags(
      PatchProductTagsRequest request, UserIdentitySnapshot userIdentitySnapshot, Product before) {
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
