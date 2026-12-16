package com.memecommerce.commerce.catalog.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Getter;

@Getter
public final class MarkCommerceCatalogPolicyViolationRequest {
  private final String id;
  private final String sub;
  private final String role;

  public MarkCommerceCatalogPolicyViolationRequest(String id, String sub, String role) {
    this.id = ValidationAssert.requireNonBlank("id", id).trim();
    int separator = this.id.indexOf('#');
    if (separator <= 0 || separator == this.id.length() - 1)
      throw new IllegalArgumentException("카탈로그 ID는 SOURCE_TYPE#원본ID 형식이어야 합니다.");
    this.sub = ValidationAssert.requireNonBlank("sub", sub).trim();
    this.role = role == null ? "" : role;
  }
}
