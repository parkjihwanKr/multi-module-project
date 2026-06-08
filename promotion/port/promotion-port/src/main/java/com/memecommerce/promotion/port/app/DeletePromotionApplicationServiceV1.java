package com.memecommerce.promotion.port.app;

import com.memecommerce.promotion.port.usecase.request.SoftDeleteOrRestorePromotionRequest;

public interface DeletePromotionApplicationServiceV1 {
  void softDeleteOrRestore(SoftDeleteOrRestorePromotionRequest request);
}
