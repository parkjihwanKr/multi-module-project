package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.policy.ApproveMemeEmojiFinalPolicy;
import java.util.Set;

public class ApproveMemeEmojiFinalPolicyImplV1 implements ApproveMemeEmojiFinalPolicy {
  private static final Set<MemeEmojiPackStatus> APPROVABLE = Set.of(
      MemeEmojiPackStatus.FINAL_PENDING,
      MemeEmojiPackStatus.FINAL_ADMIN_APPROVED,
      MemeEmojiPackStatus.FINAL_OWNER_APPROVED);

  @Override
  public void validateCanApproveFinal(boolean isAdmin, boolean isOwner, MemeEmojiPack memeEmojiPack) {
    if (!isAdmin && !isOwner) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    if (!APPROVABLE.contains(memeEmojiPack.getStatus())) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS, memeEmojiPack.getStatus().getCode());
    }
    if (memeEmojiPack.getFinalRejected()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    if (isAdmin && memeEmojiPack.getFinalApprovedByAdmin()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    if (isOwner && memeEmojiPack.getFinalApprovedByOwner()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
  }
}
