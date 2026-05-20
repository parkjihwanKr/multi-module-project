package com.memecommerce.emoji.app.policy.get;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;

public class GetEmojiPolicyImplV1 implements GetEmojiPolicy{

  @Override
  public void validate(EmojiPack emojiPack){
    if (emojiPack.getStatus().equals(EmojiPackStatus.PENDING))
      throw new EmojiCustomException(EmojiExceptionCode.PENDING_STATUS);
    if (emojiPack.getIsDeleted())
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_DELETED_ITEM);
  }
}
