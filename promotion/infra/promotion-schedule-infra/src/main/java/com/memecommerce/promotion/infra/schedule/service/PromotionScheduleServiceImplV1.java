package com.memecommerce.promotion.infra.schedule.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.infra.schedule.repository.PromotionScheduleDdbAdapterV1;
import com.memecommerce.promotion.port.schedule.service.PromotionScheduleServiceV1;
import com.memecommerce.promotion.port.schedule.usecase.command.RecordPromotionPerformanceCommand;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionScheduleServiceImplV1 implements PromotionScheduleServiceV1 {
  private final Clock clock;
  private final PromotionScheduleDdbAdapterV1 repository;

  @Override
  public int softDelete(List<Promotion> softDeleteTargets) {
    return repository.softDelete(softDeleteTargets, getNow());
  }

  @Override
  public int hardDelete(List<Promotion> hardDeleteTargets) {
    return repository.hardDelete(hardDeleteTargets);
  }

  @Override
  public Promotion recordStartPerformance(RecordPromotionPerformanceCommand command) {
    return repository.recordStartPerformance(command, getNow());
  }

  @Override
  public Promotion recordEndPerformance(RecordPromotionPerformanceCommand command) {
    return repository.recordEndPerformance(command, getNow());
  }

  private Instant getNow() {
    return Instant.now(clock);
  }
}
