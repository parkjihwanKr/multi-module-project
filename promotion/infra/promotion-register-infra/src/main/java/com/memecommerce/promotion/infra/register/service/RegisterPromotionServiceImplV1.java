package com.memecommerce.promotion.infra.register.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.domain.factory.PromotionFactory;
import com.memecommerce.promotion.infra.register.repository.RegisterPromotionQueryDdbAdapterV1;
import com.memecommerce.promotion.infra.register.repository.RegisterPromotionTxnDdbAdapterV1;
import com.memecommerce.promotion.port.register.service.RegisterPromotionServiceV1;
import com.memecommerce.promotion.port.register.usecase.command.RegisterPromotionCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RegisterPromotionServiceImplV1 implements RegisterPromotionServiceV1 {

  private final Clock clock;
  private final PromotionFactory factory;
  private final RegisterPromotionTxnDdbAdapterV1 txnAdapter;
  private final RegisterPromotionQueryDdbAdapterV1 queryAdapter;

  @Override
  public int countOverlappingRegistrationPeriod(Instant startAt, Instant endAt) {
    return queryAdapter.countOverlappingRegistrationPeriod(startAt, endAt);
  }

  @Override
  public boolean existsByTargetIdAndType(String targetId, PromotionType type) {
    return queryAdapter.existsByTargetIdAndType(targetId, type);
  }

  @Override
  public Promotion register(RegisterPromotionCommand command) {
    // 1) 등록 요청으로 프로모션을 생성한다.
    Promotion promotion =
        factory
            .register(
                command.getTargetType(),
                command.getTargetId(),
                command.getTargetName(),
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
                Instant.now(clock))
            .withTimeSaleDetails(command.getTimeSaleDetails());

    // 2) 프로모션과 사용자별 요약을 함께 저장한다.
    txnAdapter.create(promotion);

    return promotion;
  }
}
