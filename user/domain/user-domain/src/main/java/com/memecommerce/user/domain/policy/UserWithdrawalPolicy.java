package com.memecommerce.user.domain.policy;

import java.time.Duration;
import java.time.Instant;

public final class UserWithdrawalPolicy {
  public static final String PENDING = "PENDING";
  public static final String FINALIZING = "FINALIZING";
  private static final Duration RESTORE_PERIOD = Duration.ofDays(7);

  private UserWithdrawalPolicy() {}

  public static Instant cutoff(Instant now) {
    return now.minus(RESTORE_PERIOD);
  }
}
