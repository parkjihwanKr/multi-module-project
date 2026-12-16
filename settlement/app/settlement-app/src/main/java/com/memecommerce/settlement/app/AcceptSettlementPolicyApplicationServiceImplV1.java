package com.memecommerce.settlement.app;

import com.memecommerce.settlement.contract.app.AcceptSettlementPolicyApplicationServiceV1;
import com.memecommerce.settlement.contract.usecase.request.AcceptSettlementPolicyRequest;
import com.memecommerce.settlement.contract.usecase.response.SettlementPolicyAcceptanceResponse;
import com.memecommerce.settlement.app.policy.SettlementCommissionPolicy;
import com.memecommerce.settlement.domain.entity.SettlementPolicyAcceptance;
import com.memecommerce.settlement.port.service.SettlementLedgerServiceV1;
import java.time.Clock;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class AcceptSettlementPolicyApplicationServiceImplV1 implements AcceptSettlementPolicyApplicationServiceV1 {
  private final SettlementLedgerServiceV1 ledger;
  private final SettlementCommissionPolicy policy;
  private final Clock clock;

  @Override
  public SettlementPolicyAcceptanceResponse execute(AcceptSettlementPolicyRequest request) {
    if (!request.policyAccepted()) throw new IllegalArgumentException("정책 동의가 필요합니다.");
    var now = clock.instant();
    if (!SettlementCommissionPolicy.VERSION.equals(request.policyVersion()) || !policy.appliesAt(now))
      throw new IllegalArgumentException("정책 버전을 다시 확인해 주세요.");
    ledger.accept(new SettlementPolicyAcceptance(request.userId(), request.policyVersion(), true, now));
    return new SettlementPolicyAcceptanceResponse(true, request.policyVersion());
  }
}
