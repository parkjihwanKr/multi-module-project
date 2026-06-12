package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.policy.ApproveMemeEmojiDraftPolicy;
import java.util.Set;

public class ApproveMemeEmojiDraftPolicyImplV1 implements ApproveMemeEmojiDraftPolicy {
  private static final Set<MemeEmojiPackStatus> APPROVABLE = Set.of(
      MemeEmojiPackStatus.REVIEW_PENDING,
      MemeEmojiPackStatus.DRAFT_ADMIN_APPROVED,
      MemeEmojiPackStatus.DRAFT_ILLUSTRATOR_APPROVED);

  @Override
  public void validateCanApproveDraft(boolean isAdmin, boolean isIllustrator, MemeEmojiPack memeEmojiPack) {
    // 1) 어드임 & 일러스트레이터가 아니면, 권한 없음.
    if (!isAdmin && !isIllustrator)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);

    // 2) 전이 불가능 상태일 때, 다음 단계로 갈 수 없음.
    if (!MemeEmojiPackStatus.isAvailableDraftApproved(memeEmojiPack.getStatus())) {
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
