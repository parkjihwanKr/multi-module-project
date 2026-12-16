package com.memecommerce.emoji.app.policy.softdelete;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiPackRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public class SoftDeleteEmojiPolicyImplV1 implements SoftDeleteEmojiPolicy {

  @Override
  public void validate(
      SoftDeleteEmojiPackRequest request,
      UserIdentitySnapshot userIdentitySnapshot, EmojiPack before) {
    if (!userIdentitySnapshot.getSub().equals(before.getOwnerSub()))
      throw new EmojiCustomException(EmojiExceptionCode.UNAUTHORIZED);

    if (request.isFlags()) {
      validateSoftDelete(before);
      return;
    }

    validateRestore(before);
  }

  private void validateSoftDelete(EmojiPack before) {
    if (before.getIsDeleted() || before.getDeletedAt() != null)
      throw new EmojiCustomException(EmojiExceptionCode.SAME_DELETE_OR_RESTORE_REQUEST);
  }

  private void validateRestore(EmojiPack before) {
    if (EmojiPackStatus.REJECTED.equals(before.getStatus()))
      throw new EmojiCustomException(EmojiExceptionCode.REJECTED_STATUS_CANNOT_RESTORE);

    if (!before.getIsDeleted() && before.getDeletedAt() == null)
      throw new EmojiCustomException(EmojiExceptionCode.SAME_DELETE_OR_RESTORE_REQUEST);
  }
}
