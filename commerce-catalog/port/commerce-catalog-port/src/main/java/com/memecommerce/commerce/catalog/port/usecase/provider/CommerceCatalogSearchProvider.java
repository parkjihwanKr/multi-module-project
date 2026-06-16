package com.memecommerce.commerce.catalog.port.usecase.provider;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;

public enum CommerceCatalogSearchProvider {

  ALGOLIA,
  OPEN_SEARCH_SERVERLESS;

  public static CommerceCatalogSearchProvider from(String value) {
    if (value == null || value.isBlank()) {
      return OPEN_SEARCH_SERVERLESS;
    }

    String normalized = value.trim()
        .replace("-", "_")
        .toUpperCase();
    if ("OPENSEARCH".equals(normalized) || "OPEN_SEARCH".equals(normalized)) {
      return OPEN_SEARCH_SERVERLESS;
    }

    for (CommerceCatalogSearchProvider provider : values()) {
      if (provider.name().equals(normalized)) {
        return provider;
      }
    }

    throw new CommerceCatalogCustomException(
        CommerceCatalogExceptionCode.UNSUPPORTED_SEARCH_PROVIDER);
  }
}
