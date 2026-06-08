package com.memecommerce.commerce.catalog.port.usecase.response;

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
}
