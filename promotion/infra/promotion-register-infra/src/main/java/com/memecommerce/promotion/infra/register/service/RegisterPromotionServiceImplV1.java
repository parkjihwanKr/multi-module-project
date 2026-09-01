package com.memecommerce.promotion.infra.register.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.factory.PromotionFactory;
import com.memecommerce.promotion.infra.register.repository.RegisterPromotionRepositoryV1;
import com.memecommerce.promotion.port.register.service.RegisterPromotionServiceV1;
import com.memecommerce.promotion.port.register.usecase.command.RegisterPromotionCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RegisterPromotionServiceImplV1 implements RegisterPromotionServiceV1 {

  private final Clock clock;
  private final PromotionFactory factory;
  private final RegisterPromotionRepositoryV1 repository;

  public Promotion register(RegisterPromotionCommand command) {
    Promotion promotion =
        factory.register(
            command.getTargetType(),
            command.getTargetId(),
            command.getTargetStatus(),
            command.getTargetSaleStartAt(),
            command.getTargetSaleEndAt(),
            command.getSub(),
            command.getType(),
            command.getTitle(),
            command.getDescription(),
            command.getPromotionFee(),
            command.getStartAt(),
            command.getEndAt(),
            Instant.now(clock));

    repository.create(promotion);

    return promotion;
  }
}
