package com.memecommerce.emoji.app.policy.patch;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.usecase.request.ReplacePrimaryEmojiImageRequest;

public class ReplacePrimaryEmojiImagePolicyImplV1
    implements ReplacePrimaryEmojiImagePolicy{

  @Override
  public void validate(ReplacePrimaryEmojiImageRequest request, EmojiPack before){
    if (before.getIsDeleted())
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_DELETED_ITEM);
    if (!request.getSub().equals(before.getOwnerSub()))
      throw new EmojiCustomException(EmojiExceptionCode.UNAUTHORIZED);
  }
}
