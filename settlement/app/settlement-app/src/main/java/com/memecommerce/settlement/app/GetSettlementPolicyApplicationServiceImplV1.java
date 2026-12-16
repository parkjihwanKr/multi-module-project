package com.memecommerce.settlement.app;

import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.settlement.contract.app.GetSettlementPolicyApplicationServiceV1;
import com.memecommerce.settlement.contract.usecase.request.GetSettlementPolicyRequest;
import com.memecommerce.settlement.contract.usecase.response.SettlementPolicyResponse;
import com.memecommerce.settlement.app.policy.SettlementCommissionPolicy;
import com.memecommerce.settlement.port.service.SettlementLedgerServiceV1;
import com.memecommerce.settlement.port.service.SettlementPolicyDocumentServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class GetSettlementPolicyApplicationServiceImplV1 implements GetSettlementPolicyApplicationServiceV1 {
  private final SettlementLedgerServiceV1 ledger;
  private final SettlementCommissionPolicy policy;
  private final SettlementPolicyDocumentServiceV1 documents;

  @Override
  public SettlementPolicyResponse execute(GetSettlementPolicyRequest request) {
    var version = SettlementCommissionPolicy.VERSION;
    return new SettlementPolicyResponse(version, SettlementCommissionPolicy.RATE_PERCENT,
        UseCaseSupport.isoInstant(policy.effectiveAt()), ledger.hasAccepted(request.userId(), version),
        documents.getDocumentUrl(version));
  }
}
