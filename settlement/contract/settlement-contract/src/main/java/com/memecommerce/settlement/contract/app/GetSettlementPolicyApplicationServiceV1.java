package com.memecommerce.settlement.contract.app;

import com.memecommerce.settlement.contract.usecase.request.GetSettlementPolicyRequest;
import com.memecommerce.settlement.contract.usecase.response.SettlementPolicyResponse;

public interface GetSettlementPolicyApplicationServiceV1 {
  SettlementPolicyResponse execute(GetSettlementPolicyRequest request);
}
