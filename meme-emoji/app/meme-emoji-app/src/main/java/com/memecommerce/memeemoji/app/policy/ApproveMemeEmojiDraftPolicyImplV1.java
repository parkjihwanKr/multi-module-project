package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.policy.ApproveMemeEmojiDraftPolicy;
import java.util.Set;

public class ApproveMemeEmojiDraftPolicyImplV1 implements ApproveMemeEmojiDraftPolicy {
  private static final Set<MemeEmojiStatus> APPROVABLE = Set.of(
      MemeEmojiStatus.PENDING,
      MemeEmojiStatus.DRAFT_ADMIN_APPROVED,
      MemeEmojiStatus.DRAFT_ILLUSTRATOR_APPROVED);

  @Override
  public void validateCanApproveDraft(boolean isAdmin, boolean isIllustrator, MemeEmoji memeEmoji) {
    // 1) ADMIN 또는 ILLUSTRATOR만 draft 승인에 참여할 수 있도록 체크
    if (!isAdmin && !isIllustrator) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    // 2) 현재 상태가 draft 승인 흐름에서 허용되는 상태인지 체크
    if (!APPROVABLE.contains(memeEmoji.getStatus())) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS, memeEmoji.getStatus().getCode());
    }
    // 3) 누군가 이미 draft를 거절한 경우에는 이후 승인을 막기
    if (memeEmoji.getDraftRejected()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    // 4) 같은 역할이 이미 승인한 상태라면 중복 승인을 막기
    if (isAdmin && memeEmoji.getDraftApprovedByAdmin()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    if (isIllustrator && memeEmoji.getDraftApprovedByIllustrator()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
  }
}
