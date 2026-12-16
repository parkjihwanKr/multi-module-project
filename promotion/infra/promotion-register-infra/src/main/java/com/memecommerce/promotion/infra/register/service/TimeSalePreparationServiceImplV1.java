package com.memecommerce.promotion.infra.register.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.infra.register.repository.TimeSalePreparationDdbAdapterV1;
import com.memecommerce.promotion.port.register.service.TimeSalePreparationServiceV1;
import java.time.Instant;
import java.util.List;

public final class TimeSalePreparationServiceImplV1 implements TimeSalePreparationServiceV1 {
  private final TimeSalePreparationDdbAdapterV1 adapter;
  private final com.memecommerce.platform.aws.ddb.retry.RetryTaskDdbAdapter retries;
  private final java.time.Clock clock;
  private final TimeSaleCapacityService capacity;

  public TimeSalePreparationServiceImplV1(TimeSalePreparationDdbAdapterV1 adapter) {
    this(adapter, null, java.time.Clock.systemUTC(), null);
  }

  public TimeSalePreparationServiceImplV1(
      TimeSalePreparationDdbAdapterV1 adapter,
      com.memecommerce.platform.aws.ddb.retry.RetryTaskDdbAdapter retries,
      java.time.Clock clock,
      TimeSaleCapacityService capacity) {
    this.adapter = adapter;
    this.retries = retries;
    this.clock = clock;
    this.capacity = capacity;
  }

  public List<Promotion> getDue(Instant now) {
    return execute(() -> adapter.getDue(now));
  }

  public boolean isPrepared(String id) {
    return execute(() -> isPreparedInternal(id));
  }

  private boolean isPreparedInternal(String id) {
    boolean prepared = adapter.isPrepared(id);
    if (prepared && retries != null && retries.get("TIME_SALE_PREPARE#" + id).isPresent())
      retries.completeCommitted("TIME_SALE_PREPARE#" + id);
    return prepared;
  }

  public void prepare(Promotion promotion) {
    execute(() -> { prepareInternal(promotion); return null; });
  }

  private void prepareInternal(Promotion promotion) {
    if (retries == null) {
      adapter.prepare(promotion);
      return;
    }
    String id = "TIME_SALE_PREPARE#" + promotion.getId();
    retries.createIfAbsent(
        com.memecommerce.common.contract.retry.RetryTask.of(
            id,
            "TIME_SALE_PREPARE",
            promotion.getId(),
            com.memecommerce.common.contract.retry.RetryState.pending(
                clock.instant(), promotion.getEndAt())));
    var task = retries.claim(id);
    if (task.getRetryState().isTerminal()) return;
    try {
      adapter.prepare(promotion);
      retries.done(task);
    } catch (RuntimeException error) {
      retries.failed(task, "TIME_SALE_PREPARE_FAILED", "타임세일 재고·스냅샷 준비에 실패했습니다.", true);
      throw error;
    }
  }

  public void settleDue(Instant now) {
    execute(() -> {
      adapter.settleDue(now);
      if (capacity != null) capacity.reconcile(adapter.needsCapacity(now));
      return null;
    });
  }

  private static <T> T execute(java.util.function.Supplier<T> action) {
    try {
      return action.get();
    } catch (PromotionCustomException exception) {
      throw exception;
    } catch (RuntimeException exception) {
      throw PromotionCustomException.operationFailed("타임세일 저장·정산 처리에 실패했습니다.", exception);
    }
  }
}
