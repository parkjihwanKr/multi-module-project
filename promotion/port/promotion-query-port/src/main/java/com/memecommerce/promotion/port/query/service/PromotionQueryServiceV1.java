package com.memecommerce.promotion.port.query.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionSummary;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.port.query.usecase.GetMyPromotionPageQuery;
import com.memecommerce.promotion.port.query.usecase.GetPromotionListQuery;
import com.memecommerce.promotion.port.query.usecase.GetPromotionSummaryPageQuery;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PromotionQueryServiceV1 {
  Promotion getById(String id);
  List<Promotion> getList(GetPromotionListQuery query);
  PageResult<Promotion> getPromotionSummaryPage(GetPromotionSummaryPageQuery query);
  PageResult<Promotion> getMyPromotionPage(GetMyPromotionPageQuery query);
  Optional<PromotionSummary> getSummaryBySub(String sub);
  List<Promotion> getScheduleStartTargets(Instant now);
  List<Promotion> getScheduleEndTargets(Instant now);
  List<Promotion> getSoftDeleteTargets(Instant now);
  List<Promotion> getHardDeleteTargets(Instant now);
  List<Promotion> getMyList(String sub);
  int countOverlappingRegistrationPeriod(PromotionType type, Instant startAt, Instant endAt);
  int countOverlappingRegistrationPeriod(Instant startAt, Instant endAt);
  List<Promotion> getOverlappingRegistrationPeriods(Instant startAt, Instant endAt);
}
