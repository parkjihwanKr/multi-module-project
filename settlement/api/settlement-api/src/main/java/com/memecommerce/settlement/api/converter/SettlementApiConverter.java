package com.memecommerce.settlement.api.converter;

import com.memecommerce.settlement.api.dto.SettlementRequestDto.AcceptPolicyDto;
import com.memecommerce.settlement.api.dto.SettlementRequestDto.RecordPayoutDto;
import com.memecommerce.settlement.contract.usecase.request.AcceptSettlementPolicyRequest;
import com.memecommerce.settlement.contract.usecase.request.GetSettlementPageRequest;
import com.memecommerce.settlement.contract.usecase.request.RecordSettlementPayoutRequest;
import java.time.YearMonth;

public final class SettlementApiConverter {
  private SettlementApiConverter() {}

  public static AcceptSettlementPolicyRequest toRequest(String userId, AcceptPolicyDto dto) {
    return new AcceptSettlementPolicyRequest(userId, dto.getPolicyVersion(), Boolean.TRUE.equals(dto.getPolicyAccepted()));
  }

  public static GetSettlementPageRequest toPageRequest(String sellerId, String month, String cursor) {
    return new GetSettlementPageRequest(required(sellerId), YearMonth.parse(required(month)), cursor);
  }

  public static RecordSettlementPayoutRequest toRequest(String administrator, RecordPayoutDto dto) {
    return new RecordSettlementPayoutRequest(required(dto.getSellerId()), YearMonth.parse(required(dto.getMonth())),
        dto.getEntryId(), dto.getReference(), administrator);
  }

  private static String required(String value) {
    if (value == null || value.isBlank() || value.length() > 180)
      throw new IllegalArgumentException("조회 또는 지급 조건을 확인해 주세요.");
    return value.trim();
  }
}
