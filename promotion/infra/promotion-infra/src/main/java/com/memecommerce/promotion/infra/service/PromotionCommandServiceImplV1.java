package com.memecommerce.promotion.infra.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.infra.repository.PromotionTxnDdbAdapterV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.SoftDeleteOrRestorePromotionCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionCommandServiceImplV1 implements PromotionCommandServiceV1 {

  private final Clock clock;
  private final PromotionTxnDdbAdapterV1 txnAdapter;

  @Override
  public Promotion patch(PatchPromotionCommand command) {
    // 1) 수정 Command를 기반으로 프로모션 원자적 변경
    return txnAdapter.patch(command, getNow());
  }

  @Override
  public void softDelete(SoftDeleteOrRestorePromotionCommand command) {
    // 1) 삭제 Command를 기반으로 프로모션 soft delete 처리
    txnAdapter.softDelete(command, getNow());
  }

  @Override
  public void restore(SoftDeleteOrRestorePromotionCommand command) {
    // 1) 복원 Command를 기반으로 프로모션 restore 처리
    txnAdapter.restore(command, getNow());
  }

  private Instant getNow() {
    return Instant.now(clock);
  }
}
