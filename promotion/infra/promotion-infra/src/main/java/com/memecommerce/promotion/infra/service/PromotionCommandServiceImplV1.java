package com.memecommerce.promotion.infra.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.infra.repository.PromotionTxnRepositoryImplV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.SoftDeleteOrRestorePromotionCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionCommandServiceImplV1 implements PromotionCommandServiceV1 {

  private final Clock clock;
  private final PromotionTxnRepositoryImplV1 txnRepository;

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

  private Instant getNow(){
    return Instant.now(clock);
  }
}
