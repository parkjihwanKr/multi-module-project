package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.policy.ConfirmPaymentPolicy;
import java.math.BigDecimal;

public class ConfirmPaymentPolicyImplV1 implements ConfirmPaymentPolicy {

  @Override
  public void validate(
      boolean memeEmojiIsDeleted, MemeEmojiPackStatus memeEmojiPackStatus,
      BigDecimal memeEmojiAmount, Long requestAmount){
    if (memeEmojiIsDeleted || !MemeEmojiPackStatus.ACTIVE.equals(memeEmojiPackStatus))
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS);

    if (memeEmojiAmount == null
        || BigDecimal.valueOf(requestAmount).compareTo(memeEmojiAmount) != 0) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.REQUIRED_FIELDS, "결제 금액이 공란입니다.");
    }
  }
}
