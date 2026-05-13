package com.memecommerce.promotion.port.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.usecase.query.GetPromotionListQuery;
import java.time.Instant;
import java.util.List;

public interface PromotionQueryServiceV1 {
  Promotion getById(String id);
  List<Promotion> getList(GetPromotionListQuery query);
  List<Promotion> getSoftDeleteTargets(Instant now);
  List<Promotion> getHardDeleteTargets(Instant now);
}
