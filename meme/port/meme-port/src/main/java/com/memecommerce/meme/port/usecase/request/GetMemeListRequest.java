package com.memecommerce.meme.port.usecase.request;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.meme.port.order.MemeListOrder;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetMemeListRequest {
  private final String status;
  private final MemeListOrder order;
  private final PageRequest<G> pageRequest;

  @Builder
  private GetMemeListRequest(String status, String order, PageRequest<G> pageRequest) {
    this.status = PageRequest.trimToNull(status);
    this.order = order == null ? MemeListOrder.LATEST : MemeListOrder.from(order);
    this.pageRequest = pageRequest;
  }

  public static GetMemeListRequest of(
      String status, String order, PageRequest<G> pageRequest) {
    return GetMemeListRequest.builder()
        .status(status)
        .order(order)
        .pageRequest(pageRequest)
        .build();
  }
}