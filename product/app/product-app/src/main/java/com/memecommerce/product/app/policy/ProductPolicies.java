package com.memecommerce.product.app.policy;

import com.memecommerce.product.contract.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.contract.usecase.request.DeleteProductRequest;
import com.memecommerce.product.contract.usecase.request.GetProductSummaryPageRequest;
import com.memecommerce.product.contract.usecase.request.PatchProductRequest;
import com.memecommerce.product.contract.usecase.request.PatchProductTagsRequest;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.time.Instant;

public interface ProductPolicies {
  void validateCreateDraft(
      CreateProductDraftRequest request,
      UserIdentitySnapshot userIdentitySnapshot);
  void validateUpdate(
      PatchProductRequest request,
      UserIdentitySnapshot userIdentitySnapshot,
      Product before);
  void validateDelete(
      DeleteProductRequest request,
      Instant now, UserIdentitySnapshot userIdentitySnapshot,
      Product product);
  boolean isOwner(Product product, String sub);
  void validateGetDetails(Product product, boolean canAccessDeletedProducts);
  void validateGetSummarizedProductPage(GetProductSummaryPageRequest request);
  void validateCheckDuplicateName(String name);
  void validateApprove(ProductStatus status);
  void validateReject(ProductStatus status);
  void validatePatchTags(
      PatchProductTagsRequest request,
      UserIdentitySnapshot userIdentitySnapshot,
      Product before);
}
