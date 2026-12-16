package com.memecommerce.promotion.port.schedule.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import java.time.Instant;
import java.util.List;

public interface PromotionBannerManifestServiceV1 {
  void publish(List<Promotion> promotions, Instant generatedAt);
}
