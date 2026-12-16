package com.memecommerce.settlement.contract.app;

import com.memecommerce.settlement.contract.usecase.request.CaptureOrderSettlementRequest;

public interface CaptureOrderSettlementApplicationServiceV1 {
  void execute(CaptureOrderSettlementRequest request);
}
