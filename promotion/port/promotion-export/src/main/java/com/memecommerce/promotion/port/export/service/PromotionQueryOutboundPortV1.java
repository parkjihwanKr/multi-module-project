package com.memecommerce.promotion.port.export.service;

import com.memecommerce.promotion.port.export.snapshot.PromotionPaymentSnapshot;
import java.util.Optional;

public interface PromotionQueryOutboundPortV1 {
  Integer getMyPromotionTotalCount(String sub);
  Optional<PromotionPaymentSnapshot> getPaymentSnapshot(String promotionId);
}
