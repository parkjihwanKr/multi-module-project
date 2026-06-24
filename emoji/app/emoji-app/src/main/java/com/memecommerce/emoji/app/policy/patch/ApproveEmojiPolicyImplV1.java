package com.memecommerce.emoji.app.policy.patch;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public class ApproveEmojiPolicyImplV1 implements ApproveEmojiPolicy{

  private static final String NORM_ADMIN = "ADMIN";
  @Override
  public void validate(
      ApproveEmojiPackRequest request,
      UserIdentitySnapshot userIdentitySnapshot, EmojiPack update){
    if(!userIdentitySnapshot.getRole().equals(NORM_ADMIN))
      throw new EmojiCustomException(EmojiExceptionCode.UNAUTHORIZED);

    if (update.getIsDeleted())
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_DELETED_ITEM);
    if (update.getStatus().equals(EmojiPackStatus.ACTIVE))
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_ACTIVE_STATUS);
  }
}
