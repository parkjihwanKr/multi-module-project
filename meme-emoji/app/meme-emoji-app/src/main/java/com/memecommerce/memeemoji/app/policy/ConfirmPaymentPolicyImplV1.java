package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.policy.ConfirmPaymentPolicy;

public class ConfirmPaymentPolicyImplV1 implements ConfirmPaymentPolicy {

  @Override
  public void validate(boolean memeEmojiIsDeleted, MemeEmojiPackStatus memeEmojiPackStatus) {
    if (memeEmojiIsDeleted || !MemeEmojiPackStatus.ACTIVE.equals(memeEmojiPackStatus)) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS);
    }
  }
}
