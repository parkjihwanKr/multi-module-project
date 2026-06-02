package com.memecommerce.promotion.port.usecase.query;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.promotion.port.usecase.request.GetMyPromotionPageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyPromotionPageQuery {
  private final String sub;
  private final PageRequest pageRequest;

  @Builder
  private GetMyPromotionPageQuery(String sub, PageRequest pageRequest) {
    this.sub = sub;
    this.pageRequest = pageRequest;
  }

  public static GetMyPromotionPageQuery of(String sub, PageRequest pageRequest) {
    return GetMyPromotionPageQuery.builder()
        .sub(sub)
        .pageRequest(pageRequest)
        .build();
  }
}
