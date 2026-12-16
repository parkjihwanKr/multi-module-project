package com.memecommerce.promotion.port.query.usecase;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyPromotionPageQuery {
  private final String sub;
  private final PageRequest pageRequest;
  private final PromotionStatus status;

  @Builder
  private GetMyPromotionPageQuery(String sub, PageRequest pageRequest, PromotionStatus status) {
    this.sub = sub;
    this.pageRequest = pageRequest;
    this.status = status;
  }

  public static GetMyPromotionPageQuery of(
      String sub, PageRequest pageRequest, PromotionStatus status) {
    return GetMyPromotionPageQuery.builder()
        .sub(sub)
        .pageRequest(pageRequest)
        .status(status)
        .build();
  }
}
