package com.memecommerce.settlement.app;

import com.memecommerce.settlement.contract.app.CaptureOrderSettlementApplicationServiceV1;
import com.memecommerce.settlement.contract.usecase.request.CaptureOrderSettlementRequest;
import com.memecommerce.settlement.app.policy.SettlementCommissionPolicy;
import com.memecommerce.settlement.domain.entity.SettlementSnapshot;
import com.memecommerce.settlement.port.service.SettlementLedgerServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class CaptureOrderSettlementApplicationServiceImplV1 implements CaptureOrderSettlementApplicationServiceV1 {
  private final SettlementLedgerServiceV1 ledger;
  private final SettlementCommissionPolicy policy;

  @Override
  public void execute(CaptureOrderSettlementRequest request) {
    if (!policy.appliesAt(request.orderedAt()) || request.sellerId() == null || request.sellerId().isBlank()) return;
    var snapshot = new SettlementSnapshot(request.orderId(), request.lineId(), request.sellerId(), request.productId(),
        SettlementCommissionPolicy.VERSION, SettlementCommissionPolicy.RATE_PERCENT,
        request.orderedAt(), policy.calculate(request.saleAmount()));
    ledger.capture(snapshot, request.confirmedAt());
  }
}
