package com.memecommerce.memeemoji.app.policy.get;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;

public class GetMemeEmojiPolicyImplV1 implements GetMemeEmojiPolicy {

  @Override
  public void validateCanGet(
      boolean isAdmin,
      boolean isSeller,
      boolean isIllustrator,
      String requesterSub,
      MemeEmojiPack memeEmojiPack){
    if (isAdmin || isIllustrator) return;

    // 관리자 외 요청자는 역할과 무관하게 본인이 요청한 밈모지만 조회할 수 있다.
    if (isOwner(requesterSub, memeEmojiPack)) return;

    if (!MemeEmojiPackStatus.ACTIVE.equals(memeEmojiPack.getStatus()))
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
  }

  private boolean isOwner(String requesterSub, MemeEmojiPack memeEmojiPack){
    if (requesterSub == null || memeEmojiPack == null) return false;
    return requesterSub.equals(memeEmojiPack.getOwnerSub());
  }
}
