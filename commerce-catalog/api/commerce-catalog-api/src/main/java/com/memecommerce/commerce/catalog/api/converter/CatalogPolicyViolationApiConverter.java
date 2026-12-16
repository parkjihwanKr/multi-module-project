package com.memecommerce.commerce.catalog.api.converter;

import com.memecommerce.commerce.catalog.port.usecase.request.MarkCommerceCatalogPolicyViolationRequest;

public final class CatalogPolicyViolationApiConverter {
  private CatalogPolicyViolationApiConverter() {}
  public static MarkCommerceCatalogPolicyViolationRequest toRequest(String id, String sub, String role) {
    return new MarkCommerceCatalogPolicyViolationRequest(id, sub, role);
  }
}
