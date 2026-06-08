package com.memecommerce.commerce.catalog.port.usecase.query;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.port.usecase.request.GetCommerceCatalogSummaryRequest;
import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCommerceCatalogSummaryQuery {

  private final PageRequest pageRequest;
  private final CommerceCatalogType type;

  @Builder
  public GetCommerceCatalogSummaryQuery(PageRequest pageRequest, CommerceCatalogType type) {
    this.pageRequest = pageRequest;
    this.type = type;
  }

  public static GetCommerceCatalogSummaryQuery from(GetCommerceCatalogSummaryRequest request){
    return GetCommerceCatalogSummaryQuery.builder()
        .pageRequest(request.getPageRequest())
        .type(request.getType())
        .build();
  }
}
