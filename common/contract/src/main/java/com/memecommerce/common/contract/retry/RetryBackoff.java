package com.memecommerce.common.contract.retry;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.LongUnaryOperator;

/*
* 개요 : Jitter + Exponential Backoff
*
* 1. 지수 백오프
*   a. 기본 식 : initDelay * 2^n
*   b. 방법 : API 요청 실패 후, 기본식을 통한 재시도를 정해진 시간 안에 시도하는 방식
*   c. 문제점 : API 폭주 시, 겹치는 시간의 병목 현상 및 무한 재시도
*   d. 해결 방법 : 지수 백오프 방법으로 계산한 딜레이를 소숫점 단위의 난수 값을 더하거나 뺌.
*
* 2. 지터
*   a. 기본 식 : 지수 백오프 계산 식을 Random 난수 함수 생성 후, 값을 돌림
*   b. 방법 :
* */

public final class RetryBackoff {
  private RetryBackoff() {}

  public static Duration delay(int attempt) {
    return delay(attempt, Duration.ofSeconds(5), Duration.ofMinutes(3));
  }

  public static Duration delay(int attempt, Duration initDelay, Duration cap) {
    return delay(attempt, initDelay, cap, bound -> ThreadLocalRandom.current().nextLong(bound));
  }

  // 지터를 활용한 재시도 백오프 방법
  public static Duration delay(int attempt, Duration base, Duration cap, LongUnaryOperator random) {
    if (attempt < 1 || base.isNegative() || base.isZero() || cap.compareTo(base) < 0)
      throw new IllegalArgumentException("백오프 설정이 올바르지 않습니다.");
    long upper = base.toMillis();
    for (int n = 1; n < attempt && upper < cap.toMillis(); n++)
      upper = upper > cap.toMillis() / 2 ? cap.toMillis() : upper * 2;
    long millis = random.applyAsLong(Math.min(upper, cap.toMillis()) + 1);
    if (millis < 0 || millis > Math.min(upper, cap.toMillis()))
      throw new IllegalArgumentException("지터 값이 허용 범위를 벗어났습니다.");
    return Duration.ofMillis(millis);
  }
}
