package com.memecommerce.settlement.app;

import com.memecommerce.settlement.contract.app.GetSettlementPageApplicationServiceV1;
import com.memecommerce.settlement.contract.usecase.request.GetSettlementPageRequest;
import com.memecommerce.settlement.contract.usecase.response.SettlementPageResponse;
import com.memecommerce.settlement.port.service.SettlementLedgerServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class GetSettlementPageApplicationServiceImplV1 implements GetSettlementPageApplicationServiceV1 {
  private final SettlementLedgerServiceV1 ledger;

  @Override
  public SettlementPageResponse execute(GetSettlementPageRequest request) {
    var page = ledger.list(request.sellerId(), request.month(), request.cursor());
    var items = page.entries().stream().map(e -> new SettlementPageResponse.Item(e.id(),
        e.orderId(), e.productId(), e.policyVersion(), number(e.ratePercent()), number(e.saleAmount()),
        number(e.commission()), number(e.sellerProceeds()), e.confirmedAt(),
        e.payoutStatus() == null ? null : e.payoutStatus().name(), e.paidAt())).toList();
    var summary = page.summary();
    return new SettlementPageResponse(items, new SettlementPageResponse.Summary(summary.id(),
        number(summary.saleAmount()), number(summary.commission()), number(summary.sellerProceeds()),
        number(summary.pendingAmount()), number(summary.paidAmount())), page.nextCursor());
  }

  private static String number(Number value) {
    return value == null ? null : value.toString();
  }
}
