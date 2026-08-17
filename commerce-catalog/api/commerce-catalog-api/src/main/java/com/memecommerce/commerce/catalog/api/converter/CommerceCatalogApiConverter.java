package com.memecommerce.commerce.catalog.api.converter;

import com.memecommerce.commerce.catalog.api.query.SearchCatalogQueryParams;
import com.memecommerce.commerce.catalog.port.usecase.request.GetCommerceCatalogSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.request.SearchCatalogsRequest;
import com.memecommerce.common.pagination.PageRequest;
import java.util.Arrays;
import java.util.List;

public class CommerceCatalogApiConverter {
  private CommerceCatalogApiConverter(){}

  public static GetCommerceCatalogSummaryRequest toGetSummaryRequest(
      PageRequest pageRequest, String type){
    return toGetSummaryRequest(pageRequest, type, null);
  }

  public static GetCommerceCatalogSummaryRequest toGetSummaryRequest(
      PageRequest pageRequest, String type, String status){
    return toGetSummaryRequest(pageRequest, type, status, false, null);
  }

  public static GetCommerceCatalogSummaryRequest toGetSummaryRequest(
      PageRequest pageRequest, String type, String status, boolean mine, String sub){
    return GetCommerceCatalogSummaryRequest.of(pageRequest, type, status, mine, sub);
  }


  public static GetCommerceCatalogSummaryRequest toGetSummaryRequest(
      PageRequest pageRequest, String type, String status, String category, boolean mine, String sub){
    return GetCommerceCatalogSummaryRequest.of(pageRequest, type, status, category, mine, sub);
  }

  public static GetCommerceCatalogSummaryRequest toGetSummaryRequest(
      PageRequest pageRequest,
      String type,
      String status,
      String category,
      List<String> tags,
      boolean mine,
      String sub) {
    return GetCommerceCatalogSummaryRequest.of(pageRequest, type, status, category, tags, mine, sub);
  }

  public static List<String> toCatalogTagCodes(String tags) {
    if (tags == null || tags.isBlank()) {
      return List.of();
    }
    return Arrays.stream(tags.split(","))
        .map(String::trim)
        .filter(tag -> !tag.isBlank())
        .toList();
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
