package com.memecommerce.emoji.app.policy.patch;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.usecase.request.ReplacePrimaryEmojiImageRequest;

public class ReplacePrimaryEmojiImagePolicyImplV1
    implements ReplacePrimaryEmojiImagePolicy{

  @Override
  public void validate(ReplacePrimaryEmojiImageRequest request, EmojiPack before){
    if (request == null || before == null || before.getEmojiImageRefs() == null) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT);
    }
    if (!request.getEmojiPackId().equals(before.getId())) {
      throw new EmojiCustomException(EmojiExceptionCode.NOT_FOUND);
    }
    if (before.getIsDeleted())
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_DELETED_ITEM);
    if (EmojiPackStatus.REJECTED.equals(before.getStatus())) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "rejected emoji pack cannot replace primary image");
    }
    if (!request.getSub().equals(before.getOwnerSub()))
      throw new EmojiCustomException(EmojiExceptionCode.UNAUTHORIZED);

    boolean targetExists = before.getEmojiImageRefs().stream()
        .anyMatch(imageRef -> request.getEmojiImageId().equals(imageRef.getId()));
    if (!targetExists) {
      throw new EmojiCustomException(EmojiExceptionCode.NOT_FOUND_IMAGE_REF);
    }

    boolean replacedImageIsCurrentPrimary = before.getEmojiImageRefs().stream()
        .anyMatch(imageRef ->
            request.getReplacedEmojiImageId().equals(imageRef.getId())
                && Boolean.TRUE.equals(imageRef.isPrimary()));
    if (!replacedImageIsCurrentPrimary) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "replacedEmojiImageId must be the current primary emoji image id");
    }
  }
}
