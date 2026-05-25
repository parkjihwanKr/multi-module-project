package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.policy.PatchMemeEmojiPolicy;

public class PatchMemeEmojiPolicyImplV1 implements PatchMemeEmojiPolicy {

  @Override
  public void validateCanPatch(boolean isOwner, boolean isDeleted, MemeEmojiPackStatus status) {
    // 1) 소유자/소프트 딜리트 상태 체크
    if (!isOwner)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    if (isDeleted)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.ALREADY_DELETED_ITEM);

    // 2) status ACTIVE, PENDING 등등의 상태만 Patch 가능
    MemeEmojiPackStatus.isAbleToPatch(status);
  }
}
