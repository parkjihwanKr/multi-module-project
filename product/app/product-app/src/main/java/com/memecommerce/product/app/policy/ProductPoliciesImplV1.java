package com.memecommerce.product.app.policy;

import com.memecommerce.product.app.policy.approve.ApproveRejectProductPolicy;
import com.memecommerce.product.app.policy.create.CreateProductPolicy;
import com.memecommerce.product.app.policy.get.GetProductPolicy;
import com.memecommerce.product.app.policy.patch.UpdateProductPolicy;
import com.memecommerce.product.app.policy.softdelete.DeleteProductPolicy;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.port.usecase.request.DeleteProductRequest;
import com.memecommerce.product.port.usecase.request.GetProductSummaryPageRequest;
import com.memecommerce.product.port.usecase.request.PatchProductRequest;
import com.memecommerce.product.port.usecase.request.PatchProductTagsRequest;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductPoliciesImplV1 implements ProductPolicies{
  private final CreateProductPolicy create;
  private final UpdateProductPolicy update;
  private final DeleteProductPolicy delete;
  private final GetProductPolicy get;
  private final ApproveRejectProductPolicy approveReject;

  @Override
  public void validateCreateDraft(
      CreateProductDraftRequest request,
      UserIdentitySnapshot userIdentitySnapshot) {
    create.validate(request, userIdentitySnapshot);
  }

  @Override
  public void validateUpdate(
      PatchProductRequest request,
      UserIdentitySnapshot userIdentitySnapshot,
      Product before) {
    update.validate(request, userIdentitySnapshot, before);
  }

  @Override
  public void validateDelete(
      DeleteProductRequest request,
      Instant now, UserIdentitySnapshot userIdentitySnapshot,
      Product product) {
    delete.validate(request, now, userIdentitySnapshot, product);
  }

  @Override
  public boolean isOwner(Product product, String sub) {
    return get.isOwner(product, sub);
  }

  @Override
  public void validateGetDetails(Product product, boolean canAccessDeletedProducts) {
    get.validateGetDetails(product, canAccessDeletedProducts);
  }

  @Override
  public void validateGetSummarizedProductPage(GetProductSummaryPageRequest request) {
    this.get.validateGetSummarizedProductPage(request);
  }

  @Override
  public void validateCheckDuplicateName(String name) {
    get.validateDuplicateName(name);
  }

  @Override
  public void validateApprove(ProductStatus status) {
    approveReject.validate(status);
  }

  @Override
  public void validateReject(ProductStatus status) {
    approveReject.validate(status);
  }

  @Override
  public void validatePatchTags(
      PatchProductTagsRequest request,
      UserIdentitySnapshot userIdentitySnapshot,
      Product before) {
    update.validateTags(request, userIdentitySnapshot, before);
  }
}
