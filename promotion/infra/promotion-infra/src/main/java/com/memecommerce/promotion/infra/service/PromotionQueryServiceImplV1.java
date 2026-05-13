package com.memecommerce.promotion.infra.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.repository.PromotionQueryRepositoryV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.usecase.query.GetPromotionListQuery;
import java.time.Instant;
import java.util.List;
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
  public List<Promotion> getSoftDeleteTargets(Instant now) {
    return queryRepository.getSoftDeleteTargets(now);
  }

  @Override
  public List<Promotion> getHardDeleteTargets(Instant now) {
    return queryRepository.getHardDeleteTargets(now);
  }
}
