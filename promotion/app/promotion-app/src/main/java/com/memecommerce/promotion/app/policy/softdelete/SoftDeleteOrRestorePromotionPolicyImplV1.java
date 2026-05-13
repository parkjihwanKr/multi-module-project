package com.memecommerce.promotion.app.policy.softdelete;

import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.time.Instant;

public class SoftDeleteOrRestorePromotionPolicyImplV1 implements
    SoftDeleteOrRestorePromotionPolicy {
  @Override
  public void validate(Instant deletedAt, boolean isFlags){
    // 1) 삭제 요청 시 이미 삭제된 프로모션인지 검증
    if (deletedAt != null && !isFlags)
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT);

    // 2) 복원 요청 시 삭제되지 않은 프로모션인지 검증
    if (deletedAt == null && isFlags)
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT);
  }
}
