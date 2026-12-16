package com.memecommerce.commerce.catalog.port.usecase.response;

import lombok.Getter;

@Getter
public final class MarkCommerceCatalogPolicyViolationResponse {
  private final String id;
  private final String status = "POLICY_VIOLATION";
  private final boolean searchable = false;

  public MarkCommerceCatalogPolicyViolationResponse(String id) {
    this.id = id;
  }
}
