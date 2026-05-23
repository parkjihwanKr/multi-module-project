package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.policy.ConfirmPaymentPolicy;
import java.math.BigDecimal;

public class ConfirmPaymentPolicyImplV1 implements ConfirmPaymentPolicy {

  @Override
  public void validate(
      boolean memeEmojiIsDeleted, MemeEmojiStatus memeEmojiStatus,
      BigDecimal memeEmojiAmount, Long requestAmount){
    if (memeEmojiIsDeleted || !MemeEmojiStatus.ACTIVE.equals(memeEmojiStatus))
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS);

    if (memeEmojiAmount == null
        || BigDecimal.valueOf(requestAmount).compareTo(memeEmojiAmount) != 0) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.REQUIRED_FIELDS, "결제 금액이 공란입니다.");
    }
  }
}
