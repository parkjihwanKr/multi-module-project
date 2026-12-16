package com.memecommerce.settlement.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public final class SettlementConsentRequiredException extends BusinessException {
  public SettlementConsentRequiredException() {
    super("SETTLEMENT-POLICY-REQUIRED", "판매 수수료 정책에 동의해 주세요.", 403);
  }
}
