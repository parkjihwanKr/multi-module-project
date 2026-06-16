package com.memecommerce.promotion.infra.service;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionSummary;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.repository.PromotionQueryRepositoryV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.usecase.query.GetMyPromotionPageQuery;
import com.memecommerce.promotion.port.usecase.query.GetPromotionListQuery;
import com.memecommerce.promotion.port.usecase.query.GetPromotionSummaryPageQuery;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionQueryServiceImplV1 implements PromotionQueryServiceV1 {
  private final PromotionQueryRepositoryV1 queryRepository;

  @Override
  public Promotion getById(String id) {
    return queryRepository.getById(id).orElseThrow(
        () -> new PromotionCustomException(PromotionExceptionCode.NOT_FOUND));
  }

  @Override
  public List<Promotion> getList(GetPromotionListQuery query) {
    return queryRepository.getList(query);
  }

  @Override
  public PageResult<Promotion> getPromotionSummaryPage(GetPromotionSummaryPageQuery query) {
    return queryRepository.getPromotionSummaryPage(query);
  }

  @Override
  public PageResult<Promotion> getMyPromotionPage(GetMyPromotionPageQuery query) {
    return queryRepository.getMyPromotionPage(query);
  }

  @Override
  public Optional<PromotionSummary> getSummaryBySub(String sub) {
    return queryRepository.getSummaryBySub(sub);
  }

  @Override
  public List<Promotion> getSoftDeleteTargets(Instant now) {
    return queryRepository.getSoftDeleteTargets(now);
  }

  @Override
  public List<Promotion> getHardDeleteTargets(Instant now) {
    return queryRepository.getHardDeleteTargets(now);
  }

  @Override
  public List<Promotion> getMyList(String sub) {
    return queryRepository.getMyList(sub);
  }

  @Override
  public int countOverlappingRegistrationPeriod(PromotionType type, Instant startAt, Instant endAt) {
    return queryRepository.countOverlappingRegistrationPeriod(type, startAt, endAt);
  }
}
