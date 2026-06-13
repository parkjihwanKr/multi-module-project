package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.policy.CreateMemeEmojiPolicy;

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
    // 4) draft 승인 단계가 모두 끝난 DRAFT_APPROVED 상태에서만 final 단계로 넘길 수 있도록 제한
    if (!MemeEmojiPackStatus.DRAFT_APPROVED.equals(status)) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS, status.getCode());
    }
    // 5) 밈모지 리퀘스트 횟수 소진
    if (requestLimit == 0)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUEST_LIMIT_EXCEEDED);
  }
}
