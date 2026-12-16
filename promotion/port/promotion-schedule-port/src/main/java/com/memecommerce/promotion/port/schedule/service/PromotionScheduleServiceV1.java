package com.memecommerce.promotion.port.schedule.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.schedule.usecase.command.RecordPromotionPerformanceCommand;
import java.util.List;

public interface PromotionScheduleServiceV1 {
  int softDelete(List<Promotion> softDeleteTargets);

  int hardDelete(List<Promotion> hardDeleteTargets);

  Promotion recordStartPerformance(RecordPromotionPerformanceCommand command);

  Promotion recordEndPerformance(RecordPromotionPerformanceCommand command);
}
