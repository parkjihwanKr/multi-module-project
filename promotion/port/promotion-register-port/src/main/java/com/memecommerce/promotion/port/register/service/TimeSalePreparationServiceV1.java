package com.memecommerce.promotion.port.register.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import java.time.Instant;
import java.util.List;

public interface TimeSalePreparationServiceV1 {
  List<Promotion> getDue(Instant now);
  boolean isPrepared(String promotionId);
  void prepare(Promotion promotion);
  void settleDue(Instant now);
}
