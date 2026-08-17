package com.memecommerce.emoji.app.policy.patch;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public class ApproveEmojiPolicyImplV1 implements ApproveEmojiPolicy{

  private static final String ROLE_ADMIN = "ROLE_ADMIN";
  @Override
  public void validate(
      ApproveEmojiPackRequest request,
      UserIdentitySnapshot userIdentitySnapshot, EmojiPack before){
    if (!ROLE_ADMIN.equals(userIdentitySnapshot.getRole()))
      throw new EmojiCustomException(EmojiExceptionCode.UNAUTHORIZED);

    if (before.getIsDeleted())
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_DELETED_ITEM);
    if (!before.getStatus().equals(EmojiPackStatus.REVIEW_PENDING))
      throw new EmojiCustomException(EmojiExceptionCode.NOT_CHANGE_REVIEW_PENDING_STATUS);
  }
}
