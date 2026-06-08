package com.memecommerce.commerce.catalog.port.usecase.request;

import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetEmojiItemSummaryRequest {

  private final PageRequest pageRequest;
  private final String sub;

  @Builder
  private GetEmojiItemSummaryRequest(PageRequest pageRequest, String sub) {
    this.pageRequest = pageRequest;
    this.sub = sub;
  }

  public static GetEmojiItemSummaryRequest of(PageRequest pageRequest, String sub) {
    return GetEmojiItemSummaryRequest.builder()
        .pageRequest(pageRequest)
        .sub(sub)
        .build();
  }
}
