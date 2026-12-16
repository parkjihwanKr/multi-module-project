package com.memecommerce.settlement.infra.service;

import com.memecommerce.settlement.infra.repository.SettlementQueryDdbAdapterV1;
import com.memecommerce.settlement.port.export.SettlementConsentOutboundPortV1;

public final class SettlementConsentOutboundPortImplV1 implements SettlementConsentOutboundPortV1 {
  private final SettlementQueryDdbAdapterV1 query;
  private final String version;

  public SettlementConsentOutboundPortImplV1(SettlementQueryDdbAdapterV1 query, String version) {
    this.query = query;
    this.version = version;
  }

  @Override
  public boolean allowsSubmission(String userId) {
    return query.hasAccepted(userId, version);
  }
}
