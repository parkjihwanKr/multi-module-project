package com.memecommerce.commerce.catalog.port.usecase.query;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.port.usecase.request.GetEmojiItemSummaryRequest;
import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetEmojiItemSummaryQuery {

  private final PageRequest pageRequest;
  private final String sub;
  private final CommerceCatalogType type;

  @Builder
  private GetEmojiItemSummaryQuery(
      PageRequest pageRequest, String sub, CommerceCatalogType type) {
    this.pageRequest = pageRequest;
    this.sub = sub;
    this.type = type;
  }

  public static GetEmojiItemSummaryQuery from(
      GetEmojiItemSummaryRequest request, CommerceCatalogType type){
    return GetEmojiItemSummaryQuery.builder()
        .pageRequest(request.getPageRequest())
        .sub(request.getSub())
        .type(type)
        .build();
  }
}
