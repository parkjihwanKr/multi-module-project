package com.memecommerce.product.app.policy;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.port.usecase.request.GetSummarizedProductPageRequest;
import com.memecommerce.product.port.usecase.request.UpdateProductRequest;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductPoliciesImplV1 implements ProductPolicies{
  private final CreateProductPolicy create;
  private final UpdateProductPolicy update;
  private final DeleteProductPolicy delete;
  private final QueryProductPolicy query;
  private final ApproveRejectProductPolicy approveReject;

  @Override
  public void validateCreateDraft(CreateProductDraftRequest request) {
    create.validate(request);
  }

  @Override
  public void validateUpdate(Product before, UpdateProductRequest request) {
    update.validate(before, request);
  }

  @Override
  public void validateDelete(Product product, String userSub) {
    delete.validate(product, userSub);
  }

  @Override
  public boolean isOwner(Product product, String sub) {
    return query.isOwner(product, sub);
  }

  @Override
  public void validateGetSummarizedProductPage(GetSummarizedProductPageRequest request) {
    this.query.validateGetSummarizedProductPage(request);
  }

  @Override
  public void validateCheckDuplicateName(String name) {
    query.validateDuplicateName(name);
  }

  @Override
  public void validateApprove(ProductStatus status) {
    approveReject.validate(status);
  }

  @Override
  public void validateReject(ProductStatus status) {
    approveReject.validate(status);
  }
}
