package com.memecommerce.promotion.port.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.usecase.query.GetPromotionListQuery;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PromotionQueryRepositoryV1 {
  Optional<Promotion> getById(String id);
  List<Promotion> getList(GetPromotionListQuery query);
  List<Promotion> getSoftDeleteTargets(Instant now);
  List<Promotion> getHardDeleteTargets(Instant now);
}
