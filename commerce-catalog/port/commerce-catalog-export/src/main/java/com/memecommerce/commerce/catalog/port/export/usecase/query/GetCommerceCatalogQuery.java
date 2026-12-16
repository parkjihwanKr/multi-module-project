package com.memecommerce.commerce.catalog.port.export.usecase.query;

import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCommerceCatalogQuery {
  private final String targetId;
  private final String targetType;

  @Builder
  private GetCommerceCatalogQuery(String targetId, String targetType) {
    this.targetId = targetId;
    this.targetType = targetType;
  }

  public static GetCommerceCatalogQuery of(String targetId, String targetType) {
    return GetCommerceCatalogQuery.builder()
        .targetId(targetId)
        .targetType(targetType)
        .build();
  }
}
