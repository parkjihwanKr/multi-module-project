package com.memecommerce.promotion.infra.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.factory.PromotionFactory;
import com.memecommerce.promotion.port.repository.PromotionAtomicRepositoryV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.RegisterPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.SoftDeleteOrRestorePromotionCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionCommandServiceImplV1 implements PromotionCommandServiceV1 {

  private final Clock clock;
  private final PromotionFactory factory;
  private final PromotionAtomicRepositoryV1 atomicRepository;

  @Override
  public Promotion register(RegisterPromotionCommand command){
    Instant now = Instant.now(clock);
    Promotion promotion =
        factory.register(
            command.getProductId(),
            command.getSub(),
            command.getType(),
            command.getTitle(),
            command.getDescription(),
            command.getPromotionFee(),
            command.getStartAt(),
            command.getEndAt(),
            now);

    atomicRepository.create(promotion);
    return promotion;
  }

  @Override
  public Promotion patch(PatchPromotionCommand command) {
    Instant now = Instant.now(clock);
    return atomicRepository.patch(command, now);
  }

  @Override
  public void softDelete(SoftDeleteOrRestorePromotionCommand command){
    Instant now = Instant.now(clock);
    atomicRepository.softDelete(command, now);
  }

  @Override
  public void restore(SoftDeleteOrRestorePromotionCommand command) {
    Instant now = Instant.now(clock);
    // 여기 true임
    atomicRepository.restore(command, now);
  }
}
