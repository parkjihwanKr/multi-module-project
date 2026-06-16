package com.memecommerce.promotion.infra.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.factory.PromotionFactory;
import com.memecommerce.promotion.port.repository.PromotionAtomicRepositoryV1;
import com.memecommerce.promotion.port.repository.PromotionTxnRepositoryV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.RegisterPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.RecordPromotionPerformanceCommand;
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
  private final PromotionTxnRepositoryV1 txnRepository;
  @Override
  public Promotion register(RegisterPromotionCommand command) {
    // 2) 등록 요청 Command를 기반으로 Promotion 도메인 생성
    Promotion promotion =
        factory.register(
            command.getTargetType(),
            command.getTargetId(),
            command.getSub(),
            command.getType(),
            command.getTitle(),
            command.getDescription(),
            command.getPromotionFee(),
            command.getStartAt(),
            command.getEndAt(),
            getNow());

    // 3) 생성된 프로모션을 원자적으로 저장
    txnRepository.create(promotion);

    // 4) 저장된 프로모션 도메인 반환
    return promotion;
  }

  @Override
  public Promotion patch(PatchPromotionCommand command) {
    // 2) 수정 Command를 기반으로 프로모션 원자적 변경
    return txnRepository.patch(command, getNow());
  }

  @Override
  public void softDelete(SoftDeleteOrRestorePromotionCommand command) {
    // 2) 삭제 Command를 기반으로 프로모션 soft delete 처리
    txnRepository.softDelete(command, getNow());
  }

  @Override
  public void restore(SoftDeleteOrRestorePromotionCommand command) {
    // 2) 복원 Command를 기반으로 프로모션 restore 처리
    txnRepository.restore(command, getNow());
  }

  @Override
  public int softDelete(List<Promotion> softDeleteTargets) {
    return txnRepository.softDelete(softDeleteTargets, getNow());
  }

  @Override
  public int hardDelete(List<Promotion> hardDeleteTargets) {
    return atomicRepository.hardDelete(hardDeleteTargets);
  }

  @Override
  public Promotion recordStartPerformance(RecordPromotionPerformanceCommand command) {
    return atomicRepository.recordStartPerformance(command, getNow());
  }

  @Override
  public Promotion recordEndPerformance(RecordPromotionPerformanceCommand command) {
    return atomicRepository.recordEndPerformance(command, getNow());
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
