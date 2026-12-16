package com.memecommerce.settlement.port.service;

import com.memecommerce.settlement.domain.entity.Settlement;
import com.memecommerce.settlement.domain.entity.SettlementMonthlySummary;
import com.memecommerce.settlement.domain.entity.SettlementPolicyAcceptance;
import com.memecommerce.settlement.domain.entity.SettlementSnapshot;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;

public interface SettlementLedgerServiceV1 {
  void accept(SettlementPolicyAcceptance acceptance);
  boolean hasAccepted(String sellerId, String policyVersion);
  void capture(SettlementSnapshot snapshot, Instant confirmedAt);
  Page list(String sellerId, YearMonth month, String cursor);
  void recordManualPayout(String sellerId, YearMonth month, String entryId, String reference,
      String administrator, Instant now);

  record Page(List<Settlement> entries, SettlementMonthlySummary summary, String nextCursor) {}
}
