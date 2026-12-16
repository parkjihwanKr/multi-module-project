package com.memecommerce.settlement.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

public final class SettlementRequestDto {
  private SettlementRequestDto() {}

  @Getter
  @Builder
  @Jacksonized
  public static final class AcceptPolicyDto {
    @NotBlank(message = "정책 버전이 필요합니다.")
    private final String policyVersion;
    @NotNull(message = "정책 동의가 필요합니다.")
    private final Boolean policyAccepted;
  }

  @Getter
  @Builder
  @Jacksonized
  public static final class RecordPayoutDto {
    @NotBlank(message = "판매자 ID가 필요합니다.")
    private final String sellerId;
    @NotBlank(message = "정산 월이 필요합니다.")
    private final String month;
    @NotBlank(message = "정산 항목이 필요합니다.")
    private final String entryId;
    @NotBlank(message = "지급 증빙 번호가 필요합니다.")
    private final String reference;
  }
}
