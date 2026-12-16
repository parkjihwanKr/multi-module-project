package com.memecommerce.settlement.app.policy;

import com.memecommerce.settlement.domain.entity.SettlementAmounts;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SettlementCommissionPolicyTest {
  private final Instant effectiveAt = Instant.parse("2026-12-01T00:00:00Z");
  private final SettlementCommissionPolicy policy = new SettlementCommissionPolicy(effectiveAt);

  @Test
  void appliesToDiscountedSalePriceAndRoundsInWon() {
    assertEquals(new SettlementAmounts(18_000, 1_800, 16_200),
        policy.calculate(BigDecimal.valueOf(18_000)));
    assertEquals(new SettlementAmounts(105, 11, 94),
        policy.calculate(BigDecimal.valueOf(105)));
  }

  @Test
  void appliesFromEffectiveInstant() {
    assertFalse(policy.appliesAt(effectiveAt.minusMillis(1)));
    assertTrue(policy.appliesAt(effectiveAt));
  }
}
