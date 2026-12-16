package com.memecommerce.settlement.infra.service;

import com.memecommerce.settlement.infra.repository.SettlementPolicyS3AdapterV1;
import com.memecommerce.settlement.port.service.SettlementPolicyDocumentServiceV1;

public final class SettlementPolicyDocumentServiceImplV1 implements SettlementPolicyDocumentServiceV1 {
  private final SettlementPolicyS3AdapterV1 adapter;

  public SettlementPolicyDocumentServiceImplV1(SettlementPolicyS3AdapterV1 adapter) {
    this.adapter = adapter;
  }

  @Override
  public String getDocumentUrl(String version) {
    return adapter.getDocumentUrl(version);
  }
}
