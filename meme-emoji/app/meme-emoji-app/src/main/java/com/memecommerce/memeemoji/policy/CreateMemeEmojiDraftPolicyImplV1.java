package com.memecommerce.memeemoji.policy;

import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;

public class CreateMemeEmojiDraftPolicyImplV1 implements CreateMemeEmojiDraftPolicy {
  @Override
  public void validateCanCreateDraft(boolean isAdmin) {
    // 1) ADMIN 권한 사용자는 meme-emoji draft를 생성할 수 없도록 제한
    if (isAdmin) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
  }
}
