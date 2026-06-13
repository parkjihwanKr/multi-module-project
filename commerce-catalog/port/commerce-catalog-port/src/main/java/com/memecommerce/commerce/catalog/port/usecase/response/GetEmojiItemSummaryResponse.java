package com.memecommerce.commerce.catalog.port.usecase.response;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.common.pagination.PageResult;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetEmojiItemSummaryResponse {

  @Builder
  public GetEmojiItemSummaryResponse() {
  }

  public static PageResult<GetEmojiItemSummaryResponse> listOf(
      PageResult<CommerceCatalog> commerceCatalogPage){
    return commerceCatalogPage.mapItems(GetEmojiItemSummaryResponse::from);
  }

  public static GetEmojiItemSummaryResponse from(CommerceCatalog commerceCatalog){
    return GetEmojiItemSummaryResponse.builder().build();
  }
}
