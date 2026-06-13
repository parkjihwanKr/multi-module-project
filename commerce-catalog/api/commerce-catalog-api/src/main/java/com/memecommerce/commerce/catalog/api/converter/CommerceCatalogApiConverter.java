package com.memecommerce.commerce.catalog.api.converter;

import com.memecommerce.commerce.catalog.port.usecase.request.GetCommerceCatalogSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.request.GetEmojiItemSummaryRequest;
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
}
