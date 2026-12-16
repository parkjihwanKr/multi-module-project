package com.memecommerce.common.contract.retry;

import java.time.Instant;

public final class RetryDeferredException extends IllegalStateException {
  private final Instant nextRetryAt;
  public RetryDeferredException(Instant nextRetryAt) {
    super("처리 중이거나 다음 재시도 시각 전입니다. 같은 키로 다시 확인하세요.");
    this.nextRetryAt = nextRetryAt;
  }
  public Instant getNextRetryAt() { return nextRetryAt; }
}
