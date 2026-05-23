package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.policy.RejectMemeEmojiFinalPolicy;
import java.util.Set;

public class RejectMemeEmojiFinalPolicyImplV1 implements RejectMemeEmojiFinalPolicy {
  private static final Set<MemeEmojiStatus> REJECTABLE = Set.of(
      MemeEmojiStatus.FINAL_PENDING,
      MemeEmojiStatus.FINAL_ADMIN_APPROVED,
      MemeEmojiStatus.FINAL_OWNER_APPROVED);

  @Override
  public void validateCanRejectFinal(boolean isAdmin, boolean isOwner, MemeEmoji memeEmoji) {
    // 1) ADMIN 또는 초안 소유자만 final 반려에 참여할 수 있도록 체크
    if (!isAdmin && !isOwner) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    // 2) 현재 상태가 final 반려 흐름에서 허용되는 상태인지 체크
    if (!REJECTABLE.contains(memeEmoji.getStatus())) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS, memeEmoji.getStatus().getCode());
    }
    // 3) 누군가 이미 반려한 뒤에는 중복 반려나 후속 승인을 허용하지 않도록 막기
    if (memeEmoji.getFinalRejected()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
  }
}
