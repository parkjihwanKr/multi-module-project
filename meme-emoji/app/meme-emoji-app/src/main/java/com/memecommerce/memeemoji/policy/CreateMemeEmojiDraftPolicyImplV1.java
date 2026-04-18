package com.memecommerce.memeemoji.policy;

import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;

public class CreateMemeEmojiDraftPolicyImplV1 implements CreateMemeEmojiDraftPolicy {
  @Override
  public void validateCanCreateDraft(boolean isAdmin, boolean isDerivative) {
    // 1) ADMIN 권한 사용자는 meme-emoji draft를 생성할 수 없도록 제한
    if (isAdmin)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);

    // 2) 이모지 소유자가 2차 가공을 거부한 경우
    if (!isDerivative)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.DERIVATIVE_NOT_ALLOWED);
  }
}
