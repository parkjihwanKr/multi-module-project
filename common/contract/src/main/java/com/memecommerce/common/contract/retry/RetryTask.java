package com.memecommerce.common.contract.retry;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Getter;

@Getter
public final class RetryTask {
  // stage + "#" + aws.requestId
  private final String id;
  private final String stage;
  private final String payload;
  private final RetryState retryState;

  private RetryTask(String id, String stage, String payload, RetryState retryState) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.stage = ValidationAssert.requireNonBlank("stage", stage);
    this.payload = ValidationAssert.requireNonBlank("payload", payload);
    this.retryState = ValidationAssert.requireNonNull("retryState", retryState);
  }

  public static RetryTask of(String id, String stage, String payload, RetryState state) {
    return new RetryTask(id, stage, payload, state);
  }
}
