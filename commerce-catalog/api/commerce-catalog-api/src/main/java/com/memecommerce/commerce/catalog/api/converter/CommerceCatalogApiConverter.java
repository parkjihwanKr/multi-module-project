package com.memecommerce.commerce.catalog.api.converter;

import com.memecommerce.commerce.catalog.api.query.SearchCatalogQueryParams;
import com.memecommerce.commerce.catalog.port.usecase.request.GetCommerceCatalogSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.request.GetEmojiItemSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.request.SearchCatalogsRequest;
import com.memecommerce.common.pagination.PageRequest;

public class CommerceCatalogApiConverter {
  private CommerceCatalogApiConverter(){}

  public static GetCommerceCatalogSummaryRequest toGetSummaryRequest(
      PageRequest pageRequest, String type){
    return GetCommerceCatalogSummaryRequest.of(pageRequest, type);
  }

  public static GetEmojiItemSummaryRequest toGetEmojiItemSummaryRequest(
      PageRequest pageRequest, String sub){
    return GetEmojiItemSummaryRequest.of(pageRequest, sub);
  }

  public static SearchCatalogsRequest toSearchRequest(SearchCatalogQueryParams params) {
    return SearchCatalogsRequest.of(
        params.getTitle(),
        params.getCategory(),
        params.getTags(),
        params.getMinPrice(),
        params.getMaxPrice(),
        params.getSort(),
        params.getLimit(),
        params.getNextToken());
  }
}
