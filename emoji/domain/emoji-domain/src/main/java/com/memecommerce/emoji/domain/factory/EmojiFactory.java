package com.memecommerce.emoji.domain.factory;

import com.memecommerce.emoji.domain.entity.Emoji;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class EmojiFactory {

  public Emoji of(
      String name, String description, String ownerSub,
      String primaryImageKey, List<EmojiImageRef> emojiImageRefs, boolean isDerivative, Instant now) {
    return Emoji.Builder.builder()
        .id(UUID.randomUUID().toString())
        .ver(1L)
        .name(name)
        .description(description)
        .status(EmojiStatus.PENDING)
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
      String originalFilename, String mimeType) {
    return EmojiImageRef.Builder.builder()
        .fileKey(fileKey)
        .primary(isPrimary)
        .size(size)
        .originalFilename(originalFilename)
        .mimeType(mimeType)
        .build();
  }

  public EmojiImageRef imageRefPrimaryOf(EmojiImageRef imageRef, boolean flags){
    return imageRef.toBuilder().primary(flags).build();
  }
}