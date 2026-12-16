package com.memecommerce.common.contract.retry;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class RetryBackoffTest {
  @Test void fullJitterStartsAtZeroAndCapsWithoutOverflow() {
    assertEquals(Duration.ZERO, RetryBackoff.delay(1, Duration.ofSeconds(5), Duration.ofMinutes(3), bound -> 0));
    assertEquals(Duration.ofSeconds(5), RetryBackoff.delay(1, Duration.ofSeconds(5), Duration.ofMinutes(3), bound -> bound - 1));
    assertEquals(Duration.ofSeconds(10), RetryBackoff.delay(2, Duration.ofSeconds(5), Duration.ofMinutes(3), bound -> bound - 1));
    assertEquals(Duration.ofMinutes(3), RetryBackoff.delay(Integer.MAX_VALUE, Duration.ofSeconds(5), Duration.ofMinutes(3), bound -> bound - 1));
  }
  @Test void closingBudgetDoesNotLeakDeadlineToNextInvocation() {
    try (var scope = ExecutionBudget.start(Duration.ZERO)) {
      assertThrows(IllegalStateException.class, () -> ExecutionBudget.require(1));
    }
    assertDoesNotThrow(() -> ExecutionBudget.require(1000));
  }
  @Test void failureRecordingKeepsReservedTimeWithoutLeakingCleanupMode() {
    try (var budget = ExecutionBudget.start(Duration.ofSeconds(6))) {
      assertThrows(IllegalStateException.class, () -> ExecutionBudget.requireCall(1000));
      try (var cleanup = ExecutionBudget.cleanup()) { assertDoesNotThrow(() -> ExecutionBudget.requireCall(1000)); }
      assertThrows(IllegalStateException.class, () -> ExecutionBudget.requireCall(1000));
    }
  }
}
