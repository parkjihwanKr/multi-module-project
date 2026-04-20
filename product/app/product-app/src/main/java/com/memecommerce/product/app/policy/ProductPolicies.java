package com.memecommerce.product.app.policy;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.port.usecase.request.UpdateProductRequest;
import java.util.Map;

public interface ProductPolicies {
  void validateCreateDraft(CreateProductDraftRequest request);
  void validateUpdate(Product before, UpdateProductRequest request);
  void validateDelete(Product product, String userSub);
  boolean isOwner(Product product, String sub);
  void validateGetProductsPage(Map<String, String> query, String sub);
  void validateCheckDuplicateName(String name);
  void validateApprove(ProductStatus status);
  void validateReject(ProductStatus status);
}
