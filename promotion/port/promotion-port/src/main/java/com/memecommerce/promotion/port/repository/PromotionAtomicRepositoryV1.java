package com.memecommerce.promotion.port.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.usecase.command.RecordPromotionPerformanceCommand;
import java.time.Instant;
import java.util.List;

public interface PromotionAtomicRepositoryV1 {
  int hardDelete(List<Promotion> hardDeleteTargets);
  Promotion recordStartPerformance(RecordPromotionPerformanceCommand command, Instant now);
  Promotion recordEndPerformance(RecordPromotionPerformanceCommand command, Instant now);
}
