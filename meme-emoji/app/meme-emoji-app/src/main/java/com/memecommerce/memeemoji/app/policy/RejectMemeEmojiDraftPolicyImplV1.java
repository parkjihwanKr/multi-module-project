package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.policy.RejectMemeEmojiDraftPolicy;
import java.util.Set;

public class RejectMemeEmojiDraftPolicyImplV1 implements RejectMemeEmojiDraftPolicy {
  private static final Set<MemeEmojiPackStatus> REJECTABLE = Set.of(
      MemeEmojiPackStatus.REVIEW_PENDING,
      MemeEmojiPackStatus.DRAFT_ADMIN_APPROVED,
      MemeEmojiPackStatus.DRAFT_ILLUSTRATOR_APPROVED);

  @Override
  public void validateCanRejectDraft(boolean isAdmin, boolean isIllustrator, MemeEmojiPack memeEmojiPack) {
    if (!isAdmin && !isIllustrator) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    if (!MemeEmojiPackStatus.isAvailableDraftRejected(memeEmojiPack.getStatus())) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS, memeEmojiPack.getStatus().getCode());
    }

    if (memeEmojiPack.getDraftRejected()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }

    if (isAdmin && memeEmojiPack.getDraftApprovedByAdmin()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }

    if (isIllustrator && memeEmojiPack.getDraftApprovedByIllustrator()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
  }
}
