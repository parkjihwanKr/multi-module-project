package com.memecommerce.settlement.contract.usecase.request;

import java.time.YearMonth;

public record RecordSettlementPayoutRequest(String sellerId, YearMonth month, String entryId, String reference, String administrator) {
  public RecordSettlementPayoutRequest {
    if (entryId == null || !entryId.startsWith("ENTRY#") || reference == null || reference.isBlank()
        || reference.length() > 180)
      throw new IllegalArgumentException("정산 항목과 지급 증빙 번호가 필요합니다.");
  }
}
