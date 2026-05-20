package com.memecommerce.emoji.domain.factory;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class EmojiFactory {

  public EmojiPack of(
      String name, String description, String ownerSub,
      String primaryImageKey, List<EmojiImageRef> emojiImageRefs, boolean isDerivative, Instant now) {
    return EmojiPack.Builder.builder()
        .id(UUID.randomUUID().toString())
        .ver(1L)
        .name(name)
        .description(description)
        .status(EmojiPackStatus.PENDING)
        .ownerSub(ownerSub)
        .createdAt(now)
        .updatedAt(now)
        .isDeleted(false)
        .primaryImageKey(primaryImageKey)
        .emojiImageRefs(emojiImageRefs)
        .isDerivative(isDerivative)
        .build();
  }

  public EmojiImageRef imageRefOf(
      String fileKey, Boolean isPrimary, Long size,
      String originalFilename, String mimeType, String fileId) {
    return EmojiImageRef.Builder.builder()
        .id(fileId)
        .fileId(fileId)
        .fileKey(fileKey)
        .primary(isPrimary)
        .size(size)
        .originalFilename(originalFilename)
        .mimeType(mimeType)
        .status(EmojiImageStatus.PENDING)
        .rejectReason(null)
        .build();
  }

  public EmojiImageRef imageRefPrimaryOf(EmojiImageRef imageRef, boolean flags){
    return imageRef.toBuilder().primary(flags).build();
  }
}
