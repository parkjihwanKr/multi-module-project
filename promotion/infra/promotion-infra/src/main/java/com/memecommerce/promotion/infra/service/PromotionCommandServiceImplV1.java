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
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionCommandServiceImplV1 implements PromotionCommandServiceV1 {

  private final Clock clock;
  private final PromotionFactory factory;
  private final PromotionAtomicRepositoryV1 atomicRepository;

  @Override
  public Promotion register(RegisterPromotionCommand command) {
    // 1) 프로모션 등록 기준 시각 생성
    Instant now = Instant.now(clock);

    // 2) 등록 요청 Command를 기반으로 Promotion 도메인 생성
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

    // 3) 생성된 프로모션을 원자적으로 저장
    atomicRepository.create(promotion);

    // 4) 저장된 프로모션 도메인 반환
    return promotion;
  }

  @Override
  public Promotion patch(PatchPromotionCommand command) {
    // 1) 프로모션 수정 기준 시각 생성
    Instant now = Instant.now(clock);

    // 2) 수정 Command를 기반으로 프로모션 원자적 변경
    return atomicRepository.patch(command, now);
  }

  @Override
  public void softDelete(SoftDeleteOrRestorePromotionCommand command) {
    // 1) 프로모션 삭제 기준 시각 생성
    Instant now = Instant.now(clock);

    // 2) 삭제 Command를 기반으로 프로모션 soft delete 처리
    atomicRepository.softDelete(command, now);
  }

  @Override
  public void restore(SoftDeleteOrRestorePromotionCommand command) {
    // 1) 프로모션 복원 기준 시각 생성
    Instant now = Instant.now(clock);

    // 2) 복원 Command를 기반으로 프로모션 restore 처리
    atomicRepository.restore(command, now);
  }

  @Override
  public int softDelete(List<Promotion> softDeleteTargets) {
    Instant now = Instant.now(clock);
    return atomicRepository.softDelete(softDeleteTargets, now);
  }

  @Override
  public int hardDelete(List<Promotion> hardDeleteTargets) {
    return atomicRepository.hardDelete(hardDeleteTargets);
  }
}
