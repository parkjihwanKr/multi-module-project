package com.memecommerce.commerce.catalog.port.export.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Getter;
@Getter
public final class GetChatbotCatalogQuery {
  private final String catalogId;
  private GetChatbotCatalogQuery(String catalogId) {
    this.catalogId = ValidationAssert.requireNonBlank("catalogId", catalogId);
    if (catalogId.length() > 256) throw new IllegalArgumentException("카탈로그 ID가 너무 깁니다.");
  }
  public static GetChatbotCatalogQuery of(String catalogId) { return new GetChatbotCatalogQuery(catalogId); }
}

