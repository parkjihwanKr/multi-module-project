package com.memecommerce.common.domain.pricing;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class TimeSaleDiscountRateTest {
  @Test
  void acceptsExactlyNineDiscountRatesAndRejectsOtherInputs() {
    for (int percent = 10; percent <= 50; percent += 5) {
      assertEquals(percent, TimeSaleDiscountRate.fromInput(Integer.toString(percent)).getPercent());
    }
    for (String input : new String[] {"0", "5", "11", "55", "100", "10.0", "+10", "010", " 10", "PERCENT_10", "", "abc"}) {
      assertThrows(IllegalArgumentException.class, () -> TimeSaleDiscountRate.fromInput(input), input);
    }
    assertThrows(IllegalArgumentException.class, () -> TimeSaleDiscountRate.fromInput(null));
  }

  @Test
  void wonRoundingNeverOverstatesTheAdvertisedSaving() {
    for (int price = 1; price <= 10001; price += 7) {
      var original = BigDecimal.valueOf(price);
      for (var rate : TimeSaleDiscountRate.values()) {
        if (rate == TimeSaleDiscountRate.NONE) continue;
        var discounted = rate.apply(original);
        var actualSavingTimes100 = original.subtract(discounted).multiply(BigDecimal.valueOf(100));
        assertTrue(actualSavingTimes100.compareTo(original.multiply(BigDecimal.valueOf(rate.getPercent()))) >= 0);
        assertTrue(discounted.signum() >= 0);
      }
    }
    assertEquals(new BigDecimal("9000"), TimeSaleDiscountRate.PERCENT_10.apply(new BigDecimal("10001")));
  }

  @Test
  void rejectsFractionalAndNegativeWonPrices() {
    for (String price : new String[] {"-1", "100.01"}) {
      assertThrows(IllegalArgumentException.class, () -> TimeSaleDiscountRate.PERCENT_10.apply(new BigDecimal(price)));
    }
    assertThrows(IllegalArgumentException.class, () -> TimeSaleDiscountRate.PERCENT_10.apply(null));
    assertEquals(new BigDecimal("9000"), TimeSaleDiscountRate.PERCENT_10.apply(new BigDecimal("10000.00")));
    assertEquals(BigDecimal.ZERO, TimeSaleDiscountRate.PERCENT_50.apply(BigDecimal.ZERO));
  }
}
