package com.memecommerce.promotion.app.policy.patch;

import com.memecommerce.product.port.snapshot.ProductSalesSnapshot;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;

public interface PromotionPatchPolicy {
  void validate(Promotion before, PatchPromotionRequest request, ProductSalesSnapshot productSalesSnapshot);
}
