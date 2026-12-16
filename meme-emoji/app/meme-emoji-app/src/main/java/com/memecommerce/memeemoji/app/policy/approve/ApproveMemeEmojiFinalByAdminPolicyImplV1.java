package com.memecommerce.memeemoji.app.policy.approve;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;

public class ApproveMemeEmojiFinalByAdminPolicyImplV1
    implements ApproveMemeEmojiFinalByAdminPolicy {

  @Override
  public void validateCanApproveFinal(MemeEmojiPack memeEmojiPack, boolean isAdmin) {
    if (!isAdmin) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    if (!MemeEmojiPackStatus.FINAL_OWNER_APPROVED.equals(memeEmojiPack.getStatus())) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS, memeEmojiPack.getStatus().getCode());
    }
    if (!Boolean.TRUE.equals(memeEmojiPack.getFinalApprovedByOwner())
        || Boolean.TRUE.equals(memeEmojiPack.getFinalRejected())
        || Boolean.TRUE.equals(memeEmojiPack.getFinalApprovedByAdmin())) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
  }
}
