package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.policy.GetMemeEmojiPolicy;

public class GetMemeEmojiPolicyImplV1 implements GetMemeEmojiPolicy {

  @Override
  public void validateCanGet(
      boolean isAdmin, boolean isSeller, String requesterSub, MemeEmoji memeEmoji){
    // 1) 관리자면 어떤 상태든 조회 가능
    if (isAdmin) return;

    // 2) 판매자면 자신의 밈모지는 어떤 상태든 조회 가능
    if (isSeller && isOwner(requesterSub, memeEmoji)) return;

    // 3) 그 외에는 ACTIVE 상태만 조회 가능
    if (!MemeEmojiStatus.ACTIVE.equals(memeEmoji.getStatus()))
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
  }

  private boolean isOwner(String requesterSub, MemeEmoji memeEmoji){
    if (requesterSub == null || memeEmoji == null) return false;
    return requesterSub.equals(memeEmoji.getOwnerSub());
  }
}