package com.memecommerce.memeemoji.app.policy.create;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;

public class CreateMemeEmojiPolicyImplV1 implements CreateMemeEmojiPolicy {

  @Override
  public void validateCanCreate(
      boolean isIllustrator,
      boolean isEmojiIllustrator,
      boolean isDeleted,
      MemeEmojiPackStatus status,
      int requestLimit) {
    // 1) Illustrator 권한을 가진 사용자만 create를 진행할 수 있도록 체크
    if (!isIllustrator) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    // 2) 초안 소유자만 자신의 meme-emoji를 create할 수 있도록 체크
    if (!isEmojiIllustrator) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    // 3) 이미 삭제된 항목은 create할 수 없도록 막기
    if (isDeleted) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.ALREADY_DELETED_ITEM);
    }
    // 4) 최종안 대기로 배정된 항목만 최종안을 제출할 수 있다.
    if (!MemeEmojiPackStatus.FINAL_PENDING.equals(status)) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS, status.getCode());
    }
    // 5) 밈모지 리퀘스트 횟수 소진
    if (requestLimit == 0)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUEST_LIMIT_EXCEEDED);
  }
}
