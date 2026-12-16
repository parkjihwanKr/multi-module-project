package com.memecommerce.settlement.app.policy;

import com.memecommerce.settlement.domain.entity.SettlementAmounts;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;

public final class SettlementCommissionPolicy {
  public static final String VERSION = "v1";
  public static final int RATE_PERCENT = 10;
  private final Instant effectiveAt;

  public SettlementCommissionPolicy(Instant effectiveAt) {
    this.effectiveAt = Objects.requireNonNull(effectiveAt, "effectiveAt");
  }

  public Instant effectiveAt() {
    return effectiveAt;
  }

  public boolean appliesAt(Instant orderedAt) {
    return !orderedAt.isBefore(effectiveAt);
  }

  public SettlementAmounts calculate(BigDecimal saleAmount) {
    long basis = saleAmount.longValueExact();
    if (basis < 0) throw new IllegalArgumentException("Sale amount cannot be negative");
    long fee = saleAmount.multiply(BigDecimal.valueOf(RATE_PERCENT, 2))
        .setScale(0, RoundingMode.HALF_UP).longValueExact();
    return new SettlementAmounts(basis, fee, basis - fee);
  }
}
