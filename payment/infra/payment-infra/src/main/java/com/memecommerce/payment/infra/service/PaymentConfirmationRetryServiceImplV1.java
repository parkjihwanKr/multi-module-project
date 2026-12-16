package com.memecommerce.payment.infra.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.contract.retry.RetryTask;
import com.memecommerce.common.contract.retry.RetryState;
import com.memecommerce.payment.contract.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.port.service.PaymentConfirmationRetryServiceV1;
import com.memecommerce.platform.aws.ddb.retry.RetryTaskDdbAdapter;
import java.time.Clock;
import java.time.Duration;
import java.util.List;

public final class PaymentConfirmationRetryServiceImplV1 implements PaymentConfirmationRetryServiceV1 {
  private final RetryTaskDdbAdapter adapter;
  private final Clock clock;
  private final ObjectMapper mapper = new ObjectMapper();
  public PaymentConfirmationRetryServiceImplV1(RetryTaskDdbAdapter adapter, Clock clock) {
    this.adapter = adapter; this.clock = clock;
  }
  @Override public RetryTask claim(ConfirmOrderPaymentRequest request) {
    try {
      RetryTask task = adapter.createIfAbsent(RetryTask.of("PG_CONFIRM#" + request.getOrderId(),
          "PG_CONFIRM", mapper.writeValueAsString(request),
          RetryState.pending(clock.instant(), clock.instant().plus(Duration.ofHours(24)))));
      return adapter.claim(task.getId());
    } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
      throw new IllegalArgumentException("결제 재시도 요청을 직렬화할 수 없습니다.", e);
    }
  }
  @Override public void done(RetryTask task) { adapter.done(task); }
  @Override public void failed(RetryTask task, String code, boolean retryable) {
    adapter.failed(task, code, "결제 결과 확인 또는 저장에 실패했습니다. 운영 로그와 PG 상태를 확인하세요.", retryable);
  }
  @Override public List<ConfirmOrderPaymentRequest> getDueRequests() {
    return adapter.due("PG_CONFIRM", 100).stream().map(task -> {
      try {
        var data = mapper.readTree(task.getPayload());
        return ConfirmOrderPaymentRequest.of(data.path("orderId").asText(), data.path("sub").asText(),
            data.path("idempotencyKey").asText(), data.path("provider").asText(),
            data.path("paymentKey").asText(), data.path("currency").asText());
      } catch (Exception e) { throw new IllegalStateException("결제 복구 요청을 읽을 수 없습니다.", e); }
    }).toList();
  }
}
