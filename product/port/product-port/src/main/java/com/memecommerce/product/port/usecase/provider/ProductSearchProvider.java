package com.memecommerce.product.port.usecase.provider;

import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;

public enum ProductSearchProvider {

  ALGOLIA,
  OPEN_SEARCH_SERVERLESS;

  public static ProductSearchProvider from(String value) {
    if (value == null || value.isBlank()) {
      return OPEN_SEARCH_SERVERLESS;
    }

    String normalized = value.trim()
        .replace("-", "_")
        .toUpperCase();
    if ("OPENSEARCH".equals(normalized) || "OPEN_SEARCH".equals(normalized)) {
      return OPEN_SEARCH_SERVERLESS;
    }

    for (ProductSearchProvider provider : values()) {
      if (provider.name().equals(normalized)) {
        return provider;
      }
    }

    throw new ProductCustomException(
        ProductExceptionCode.UNSUPPORTED_PRODUCT_SEARCH_PROVIDER);
  }
}
