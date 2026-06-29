package com.memecommerce.memeemoji.app.policy.softdelete;

import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;

public class SoftDeleteMemeEmojiPolicyImplV1 implements SoftDeleteMemeEmojiPolicy {

  @Override
  public void validateCanSoftDelete(boolean isOwner, boolean allowDeleted) {
    // 1) 소유자 검증
    if (!isOwner)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);

    // 2) 삭제가 가능한지 확인
    if (!allowDeleted)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.SAME_DELETE_OR_RESTORE_REQUEST);
  }
}
