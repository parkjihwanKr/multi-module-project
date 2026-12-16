package com.memecommerce.common.contract.retry;

import java.time.Duration;

/** 업무 시각과 분리한 단조 시계 기반 호출 예산. */
public final class ExecutionBudget implements AutoCloseable {
  private static final ThreadLocal<Long> DEADLINE = new ThreadLocal<>();
  private static final ThreadLocal<Boolean> CLEANUP = new ThreadLocal<>();
  private final Long previous;

  private ExecutionBudget(Duration duration) {
    previous = DEADLINE.get();
    long deadline = System.nanoTime() + Math.max(0, duration.toNanos());
    DEADLINE.set(previous == null ? deadline : Math.min(previous, deadline));
  }

  public static ExecutionBudget start(Duration duration) {
    return new ExecutionBudget(duration);
  }

  public static void requireCall(long operationMillis) {
    // 업무 호출 뒤 오류·완료 상태를 저장할 시간을 남긴다.
    require(operationMillis + (Boolean.TRUE.equals(CLEANUP.get()) ? 0 : 7500));
  }

  public interface CleanupScope extends AutoCloseable {
    @Override
    void close();
  }

  public static CleanupScope cleanup() {
    Boolean previous = CLEANUP.get();
    CLEANUP.set(true);
    return () -> {
      if (previous == null) CLEANUP.remove();
      else CLEANUP.set(previous);
    };
  }

  public static void require(long operationMillis) {
    Long deadline = DEADLINE.get();
    if (deadline != null && deadline - System.nanoTime() < Duration.ofMillis(operationMillis).toNanos())
      throw new IllegalStateException("호출을 완료할 실행 시간이 부족합니다. 같은 키로 다시 확인하세요.");
  }

  @Override
  public void close() {
    if (previous == null) DEADLINE.remove();
    else DEADLINE.set(previous);
  }
}
