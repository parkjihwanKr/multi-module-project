package com.memecommerce.order.infra.prepare.queue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.contract.retry.RetryState;
import com.memecommerce.common.contract.retry.RetryTask;
import com.memecommerce.order.contract.queue.QueuedProductOrder;
import com.memecommerce.platform.aws.ddb.retry.RetryTaskDdbAdapter;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import software.amazon.awssdk.services.dynamodb.model.Put;

public final class OrderQueueRetryServiceImplV1 {
  private final RetryTaskDdbAdapter adapter;
  private final Clock clock;
  private final ObjectMapper mapper;

  public OrderQueueRetryServiceImplV1(RetryTaskDdbAdapter adapter, Clock clock, ObjectMapper mapper) {
    this.adapter = adapter;
    this.clock = clock;
    this.mapper = mapper;
  }

  public RetryTask task(String stage, QueuedProductOrder order) {
    try {
      return RetryTask.of(stage + "#" + order.requestId(), stage, mapper.writeValueAsString(order),
          RetryState.pending(clock.instant(), clock.instant().plus(Duration.ofHours(1))));
    } catch (Exception e) {
      throw new IllegalArgumentException("주문 재시도 요청을 직렬화할 수 없습니다.", e);
    }
  }

  public Put initialPut(QueuedProductOrder order) { return adapter.initialPut(task("ORDER_PUBLISH", order)); }
  public RetryTask claim(String stage, QueuedProductOrder order) {
    RetryTask task = adapter.createIfAbsent(task(stage, order));
    return adapter.claim(task.getId());
  }

  public void done(RetryTask task) { adapter.done(task); }
  public void confirmProcessingCompleted(QueuedProductOrder order) {
    String id = "ORDER_PREPARE#" + order.requestId();
    if (adapter.get(id).isPresent()) adapter.completeCommitted(id);
  }
  public Instant failed(RetryTask task, String code, boolean retryable) {
    return adapter.failed(task, code, "주문 처리 중 오류가 발생했습니다. 오류 코드와 로그를 확인하세요.", retryable);
  }

  public List<QueuedProductOrder> duePublishes() {
    return adapter.due("ORDER_PUBLISH", 100).stream().map(task -> {
      try { return mapper.readValue(task.getPayload(), QueuedProductOrder.class); }
      catch (Exception e) { throw new IllegalStateException("주문 재시도 요청을 읽을 수 없습니다.", e); }
    }).toList();
  }
}
