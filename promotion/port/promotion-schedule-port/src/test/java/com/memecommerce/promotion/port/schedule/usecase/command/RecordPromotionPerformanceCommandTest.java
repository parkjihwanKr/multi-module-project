package com.memecommerce.promotion.port.schedule.usecase.command;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class RecordPromotionPerformanceCommandTest {

  @Test
  void acceptsZeroCountsForPromotionWithoutActivity() {
    assertDoesNotThrow(() -> RecordPromotionPerformanceCommand.of("promotion-1", 0L, 0L));
  }

  @Test
  void rejectsMissingPromotionIdAndNegativeCounts() {
    assertThrows(
        IllegalArgumentException.class, () -> RecordPromotionPerformanceCommand.of(" ", 0L, 0L));
    assertThrows(
        IllegalArgumentException.class,
        () -> RecordPromotionPerformanceCommand.of("promotion-1", -1L, 0L));
    assertThrows(
        IllegalArgumentException.class,
        () -> RecordPromotionPerformanceCommand.of("promotion-1", 0L, -1L));
  }
}
