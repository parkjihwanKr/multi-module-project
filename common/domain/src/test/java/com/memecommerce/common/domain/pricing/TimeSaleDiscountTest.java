package com.memecommerce.common.domain.pricing;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class TimeSaleDiscountTest {
  private static final Instant START = Instant.parse("2026-10-14T07:30:00Z");
  private static final Instant END = Instant.parse("2026-10-14T08:15:00Z");

  @Test
  void appliesOnlyWithinTheWindowAndPreservesTheBasePrice() {
    var discount = TimeSaleDiscount.of(TimeSaleDiscountRate.PERCENT_25, "promotion-1", START, END);
    var original = new BigDecimal("10000");
    assertEquals(original, discount.priceAt(original, START.minusNanos(1)));
    assertEquals(new BigDecimal("7500"), discount.priceAt(original, START));
    assertEquals(new BigDecimal("7500"), discount.priceAt(original, END.minusNanos(1)));
    assertEquals(original, discount.priceAt(original, END));
    assertEquals(0, discount.activeRate(END));
    assertEquals(new BigDecimal("10000"), original);
  }

  @Test
  void rejectsIncompleteOffersAndTreatsLegacyItemsAsUndiscounted() {
    assertThrows(IllegalArgumentException.class,
        () -> TimeSaleDiscount.of(TimeSaleDiscountRate.NONE, "promotion-1", START, END));
    assertThrows(IllegalArgumentException.class,
        () -> TimeSaleDiscount.of(TimeSaleDiscountRate.PERCENT_10, "", START, END));
    assertThrows(IllegalArgumentException.class,
        () -> TimeSaleDiscount.of(TimeSaleDiscountRate.PERCENT_10, "promotion-1", END, START));
    assertFalse(TimeSaleDiscount.none().isActive(START));
    assertEquals(0, TimeSaleDiscount.none().activeRate(START));
  }
}
