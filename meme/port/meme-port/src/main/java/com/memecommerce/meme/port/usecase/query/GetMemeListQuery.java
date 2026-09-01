package com.memecommerce.meme.port.usecase.query;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.meme.port.order.MemeListOrder;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetMemeListQuery {
  private final String status;
  private final MemeListOrder order;
  private final PageRequest pageRequest;
  private final Boolean allowDerivative;
  private final Boolean allowCommercialUse;

  @Builder
  private GetMemeListQuery(
      String status,
      MemeListOrder order,
      PageRequest pageRequest,
      Boolean allowDerivative,
      Boolean allowCommercialUse) {
    this.status = status;
    this.order = order;
    this.pageRequest = pageRequest;
    this.allowDerivative = allowDerivative;
    this.allowCommercialUse = allowCommercialUse;
  }

  public static GetMemeListQuery of(
      String status,
      MemeListOrder order,
      PageRequest pageRequest,
      Boolean allowDerivative,
      Boolean allowCommercialUse) {
    return GetMemeListQuery.builder()
        .status(status)
        .order(order)
        .pageRequest(pageRequest)
        .allowDerivative(allowDerivative)
        .allowCommercialUse(allowCommercialUse)
        .build();
  }
}
