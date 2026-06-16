package com.memecommerce.promotion.port.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionSummary;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.port.usecase.query.GetMyPromotionPageQuery;
import com.memecommerce.promotion.port.usecase.query.GetPromotionListQuery;
import com.memecommerce.promotion.port.usecase.query.GetPromotionSummaryPageQuery;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PromotionQueryRepositoryV1 {
  Optional<Promotion> getById(String id);
  List<Promotion> getList(GetPromotionListQuery query);
  PageResult<Promotion> getPromotionSummaryPage(GetPromotionSummaryPageQuery query);
  PageResult<Promotion> getMyPromotionPage(GetMyPromotionPageQuery query);
  Optional<PromotionSummary> getSummaryBySub(String sub);
  List<Promotion> getSoftDeleteTargets(Instant now);
  List<Promotion> getHardDeleteTargets(Instant now);
  List<Promotion> getMyList(String sub);
  int countOverlappingRegistrationPeriod(PromotionType type, Instant startAt, Instant endAt);
}
