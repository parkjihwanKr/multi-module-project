package com.memecommerce.settlement.app;

import com.memecommerce.settlement.contract.app.RecordSettlementPayoutApplicationServiceV1;
import com.memecommerce.settlement.contract.usecase.request.RecordSettlementPayoutRequest;
import com.memecommerce.settlement.contract.usecase.response.RecordSettlementPayoutResponse;
import com.memecommerce.settlement.port.service.SettlementLedgerServiceV1;
import java.time.Clock;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class RecordSettlementPayoutApplicationServiceImplV1 implements RecordSettlementPayoutApplicationServiceV1 {
  private final SettlementLedgerServiceV1 ledger;
  private final Clock clock;

  @Override
  public RecordSettlementPayoutResponse execute(RecordSettlementPayoutRequest request) {
    ledger.recordManualPayout(request.sellerId(), request.month(), request.entryId(),
        request.reference(), request.administrator(), clock.instant());
    return new RecordSettlementPayoutResponse(true);
  }
}
