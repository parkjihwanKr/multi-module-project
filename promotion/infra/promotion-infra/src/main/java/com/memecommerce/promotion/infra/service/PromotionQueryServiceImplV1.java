package com.memecommerce.promotion.infra.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.repository.PromotionQueryRepositoryV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.usecase.query.GetPromotionListQuery;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionQueryServiceImplV1 implements PromotionQueryServiceV1 {
  private final PromotionQueryRepositoryV1 queryRepository;

  @Override
  public Promotion getById(String id) {
    // 1) 프로모션 ID 기준 단건 조회
    return queryRepository.getById(id).orElseThrow(
        () -> new PromotionCustomException(PromotionExceptionCode.NOT_FOUND));
  }

  @Override
  public List<Promotion> getList(GetPromotionListQuery query) {
    // 1) 조회 조건 기준 프로모션 목록 조회
    return queryRepository.getList(query);
  }
}