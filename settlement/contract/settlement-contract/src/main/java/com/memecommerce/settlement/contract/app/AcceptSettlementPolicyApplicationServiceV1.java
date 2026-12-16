package com.memecommerce.settlement.contract.app;

import com.memecommerce.settlement.contract.usecase.request.AcceptSettlementPolicyRequest;
import com.memecommerce.settlement.contract.usecase.response.SettlementPolicyAcceptanceResponse;

public interface AcceptSettlementPolicyApplicationServiceV1 {
  SettlementPolicyAcceptanceResponse execute(AcceptSettlementPolicyRequest request);
}
