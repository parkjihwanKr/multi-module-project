package com.memecommerce.commerce.catalog.port.usecase.request;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCommerceCatalogSummaryRequest {

  private final PageRequest pageRequest;
  private final CommerceCatalogType type;

  @Builder
  public GetCommerceCatalogSummaryRequest(PageRequest pageRequest, String type) {
    this.pageRequest = pageRequest;
    this.type = CommerceCatalogType.fromCode(type);
  }

  public static GetCommerceCatalogSummaryRequest of(PageRequest pageRequest, String type){
    return GetCommerceCatalogSummaryRequest.builder()
        .pageRequest(pageRequest)
        .type(type)
        .build();
  }
}
