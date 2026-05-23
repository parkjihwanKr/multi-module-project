package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.policy.RejectMemeEmojiDraftPolicy;
import java.util.Set;

public class RejectMemeEmojiDraftPolicyImplV1 implements RejectMemeEmojiDraftPolicy {
  private static final Set<MemeEmojiStatus> REJECTABLE = Set.of(
      MemeEmojiStatus.PENDING,
      MemeEmojiStatus.DRAFT_ADMIN_APPROVED,
      MemeEmojiStatus.DRAFT_ILLUSTRATOR_APPROVED);

  @Override
  public void validateCanRejectDraft(boolean isAdmin, boolean isIllustrator, MemeEmoji memeEmoji) {
    // 1) ADMIN 또는 ILLUSTRATOR만 draft 반려에 참여할 수 있도록 체크
    if (!isAdmin && !isIllustrator) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    // 2) 현재 상태가 draft 반려 흐름에서 허용되는 상태인지 체크
    if (!REJECTABLE.contains(memeEmoji.getStatus())) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS, memeEmoji.getStatus().getCode());
    }
    // 3) 누군가 이미 반려한 뒤에는 중복 반려나 후속 승인을 허용하지 않도록 막기
    if (memeEmoji.getDraftRejected()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    // 4) 媛숈? ??븷???대? ?뱀씤?덈떎硫?諛섎젮濡?諛붽퓞 ???놁쓬
    if (isAdmin && memeEmoji.getDraftApprovedByAdmin()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    if (isIllustrator && memeEmoji.getDraftApprovedByIllustrator()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
  }
}
