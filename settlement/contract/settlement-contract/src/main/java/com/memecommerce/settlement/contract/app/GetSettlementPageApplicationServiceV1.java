package com.memecommerce.settlement.contract.app;

import com.memecommerce.settlement.contract.usecase.request.GetSettlementPageRequest;
import com.memecommerce.settlement.contract.usecase.response.SettlementPageResponse;

public interface GetSettlementPageApplicationServiceV1 {
  SettlementPageResponse execute(GetSettlementPageRequest request);
}
