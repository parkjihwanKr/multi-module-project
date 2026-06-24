package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.policy.GetMemeEmojiPolicy;

public class GetMemeEmojiPolicyImplV1 implements GetMemeEmojiPolicy {

  @Override
  public void validateCanGet(
      boolean isAdmin, boolean isSeller, String requesterSub, MemeEmojiPack memeEmojiPack){
    if (isAdmin) return;

    if (isSeller && isOwner(requesterSub, memeEmojiPack)) return;

    if (!MemeEmojiPackStatus.ACTIVE.equals(memeEmojiPack.getStatus()))
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
  }

  private boolean isOwner(String requesterSub, MemeEmojiPack memeEmojiPack){
    if (requesterSub == null || memeEmojiPack == null) return false;
    return requesterSub.equals(memeEmojiPack.getOwnerSub());
  }
}