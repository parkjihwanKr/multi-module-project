package com.memecommerce.meme.port.usecase.query;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.meme.port.order.MemeListOrder;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetMemeListQuery {
  private final String status;
  private final MemeListOrder order;
  private final PageRequest<G> pageRequest;

  @Builder
  private GetMemeListQuery(
      String status, MemeListOrder order, PageRequest<G> pageRequest) {
    this.status = status;
    this.order = order;
    this.pageRequest = pageRequest;
  }

  public static GetMemeListQuery of(
      String status, MemeListOrder order, PageRequest<G> pageRequest) {
    return GetMemeListQuery.builder()
        .status(status)
        .order(order)
        .pageRequest(pageRequest)
        .build();
  }
}