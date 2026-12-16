package com.memecommerce.emoji.app.policy.get;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;

public class GetEmojiPolicyImplV1 implements GetEmojiPolicy {
  @Override
  public void validate(EmojiPack emojiPack, String requesterSub, String requesterRole) {
    if (isOwner(emojiPack, requesterSub)) {
      return;
    }

    if (EmojiPackStatus.ON_SALE.equals(emojiPack.getStatus())) {
      return;
    }

    if (EmojiPackStatus.REVIEW_PENDING.equals(emojiPack.getStatus())) {
      throw new EmojiCustomException(EmojiExceptionCode.PENDING_STATUS);
    }

    throw new EmojiCustomException(EmojiExceptionCode.UNAUTHORIZED);
  }

  private boolean isOwner(EmojiPack emojiPack, String requesterSub) {
    return requesterSub != null && requesterSub.equals(emojiPack.getOwnerSub());
  }
}
