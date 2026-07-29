package com.memecommerce.commerce.catalog.port.usecase.response;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.common.pagination.PageResult;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCommerceCatalogSummaryResponse {
  private final String type;
  private final String targetId;
  private final String targetName;

  @Builder
  private GetCommerceCatalogSummaryResponse(String type, String targetId, String targetName) {
    this.type = type;
    this.targetId = targetId;
    this.targetName = targetName;
  }

  public static PageResult<GetCommerceCatalogSummaryResponse> listOf(
      PageResult<CommerceCatalog> pageResult) {
    if (pageResult == null) return PageResult.empty();
    return pageResult.mapItems(GetCommerceCatalogSummaryResponse::from);
  }

  public static GetCommerceCatalogSummaryResponse from(CommerceCatalog catalog) {
    return GetCommerceCatalogSummaryResponse.builder()
        .type(catalog.getSourceType().getCode())
        .targetId(catalog.getSourceId())
        .targetName(catalog.getName())
        .build();
  }
}
