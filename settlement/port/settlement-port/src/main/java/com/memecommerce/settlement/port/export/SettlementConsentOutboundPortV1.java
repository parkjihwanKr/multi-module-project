package com.memecommerce.settlement.port.export;

import com.memecommerce.settlement.domain.exception.SettlementConsentRequiredException;

@FunctionalInterface
public interface SettlementConsentOutboundPortV1 {
  boolean allowsSubmission(String userId);

  default void requireSubmissionConsent(String userId) {
    if (!allowsSubmission(userId)) throw new SettlementConsentRequiredException();
  }
}
