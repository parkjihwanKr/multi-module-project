package com.memecommerce.promotion.contract.app;

import com.memecommerce.promotion.contract.usecase.request.SoftDeleteOrRestorePromotionRequest;

public interface DeletePromotionApplicationServiceV1 {
  void softDeleteOrRestore(SoftDeleteOrRestorePromotionRequest request);
}
