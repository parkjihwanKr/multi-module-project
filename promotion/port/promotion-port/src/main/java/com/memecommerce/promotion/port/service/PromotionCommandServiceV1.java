package com.memecommerce.promotion.port.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.RecordPromotionPerformanceCommand;
import com.memecommerce.promotion.port.usecase.command.RegisterPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.SoftDeleteOrRestorePromotionCommand;
import java.util.List;

public interface PromotionCommandServiceV1 {
  Promotion register(RegisterPromotionCommand command);
  Promotion patch(PatchPromotionCommand command);
  void softDelete(SoftDeleteOrRestorePromotionCommand command);
  void restore(SoftDeleteOrRestorePromotionCommand command);
  int softDelete(List<Promotion> softDeleteTargets);
  int hardDelete(List<Promotion> hardDeleteTargets);
  Promotion recordStartPerformance(RecordPromotionPerformanceCommand command);
  Promotion recordEndPerformance(RecordPromotionPerformanceCommand command);
}
