package com.memecommerce.settlement.contract.app;

import com.memecommerce.settlement.contract.usecase.request.RecordSettlementPayoutRequest;
import com.memecommerce.settlement.contract.usecase.response.RecordSettlementPayoutResponse;

public interface RecordSettlementPayoutApplicationServiceV1 {
  RecordSettlementPayoutResponse execute(RecordSettlementPayoutRequest request);
}
