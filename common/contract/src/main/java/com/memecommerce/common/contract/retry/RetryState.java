package com.memecommerce.common.contract.retry;

import com.memecommerce.common.contract.ValidationAssert;
import java.time.Instant;
import lombok.Getter;

@Getter
public final class RetryState {
  // 대기·처리 중·재시도 대기·완료·최종 실패
  private final String status;
  // SDK 재시도와 구분한 해당 업무 단계의 선점 횟수
  private final int attemptCount;
  // 마지막 업무 실행을 선점한 시각
  private final Instant lastAttemptAt;
  // 지터를 적용하여 저장한 다음 재시도 가능 시각
  private final Instant nextRetryAt;
  // 마지막 실패의 분류 코드
  private final String lastErrorCode;
  // 민감정보를 제외한 마지막 실패 메시지
  private final String lastErrorMessage;
  // 강제 종료된 실행을 재선점할 수 있는 시각
  private final Instant leaseUntil;
  // 이전 실행의 완료 기록을 차단하는 소유 토큰
  private final String leaseToken;
  // 업무 재시도를 허용하는 최종 시각
  private final Instant retryDeadlineAt;

  private RetryState(String status, int attemptCount, Instant lastAttemptAt, Instant nextRetryAt,
      String lastErrorCode, String lastErrorMessage, Instant leaseUntil, String leaseToken,
      Instant retryDeadlineAt) {
    this.status = ValidationAssert.requireNonBlank("status", status);
    if (attemptCount < 0) throw new IllegalArgumentException("시도 횟수는 0 이상이어야 합니다.");
    this.attemptCount = attemptCount;
    this.lastAttemptAt = ValidationAssert.requireNonNull("lastAttemptAt", lastAttemptAt);
    this.nextRetryAt = ValidationAssert.requireNonNull("nextRetryAt", nextRetryAt);
    this.lastErrorCode = ValidationAssert.requireNonNull("lastErrorCode", lastErrorCode);
    this.lastErrorMessage = ValidationAssert.requireNonNull("lastErrorMessage", lastErrorMessage);
    this.leaseUntil = ValidationAssert.requireNonNull("leaseUntil", leaseUntil);
    this.leaseToken = ValidationAssert.requireNonNull("leaseToken", leaseToken);
    this.retryDeadlineAt = ValidationAssert.requireNonNull("retryDeadlineAt", retryDeadlineAt);
  }

  public static RetryState of(String status, int attempts, Instant lastAttempt, Instant nextRetry,
      String errorCode, String errorMessage, Instant leaseUntil, String leaseToken, Instant deadline) {
    return new RetryState(status, attempts, lastAttempt, nextRetry, errorCode, errorMessage,
        leaseUntil, leaseToken, deadline);
  }

  public static RetryState pending(Instant now, Instant deadline) {
    return of("PENDING", 0, Instant.EPOCH, now, "", "", Instant.EPOCH, "", deadline);
  }

  public boolean isTerminal() { return "DONE".equals(status) || "FAILED".equals(status); }
}
