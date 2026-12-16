package com.memecommerce.emoji.port.export.snapshot;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class EmojiPackImageSnapshot {
  private final String id;
  private final String emojiPackId;
  private final String emojiPackName;
  private final String imageKey;
  private final EmojiPackStatus emojiPackStatus;
  private final EmojiImageStatus imageStatus;
  private final String ownerSub;

  @Builder
  private EmojiPackImageSnapshot(
      String id,
      String emojiPackId,
      String emojiPackName,
      String imageKey,
      EmojiPackStatus emojiPackStatus,
      EmojiImageStatus imageStatus,
      String ownerSub) {
    this.id = id;
    this.emojiPackId = emojiPackId;
    this.emojiPackName = emojiPackName;
    this.imageKey = imageKey;
    this.emojiPackStatus = emojiPackStatus;
    this.imageStatus = imageStatus;
    this.ownerSub = ownerSub;
  }

  public static EmojiPackImageSnapshot from(EmojiPack emojiPack, EmojiImageRef imageRef) {
    return EmojiPackImageSnapshot.builder()
        .id(imageRef.getId())
        .emojiPackId(emojiPack.getId())
        .emojiPackName(emojiPack.getName())
        .imageKey(imageRef.getFileKey())
        .emojiPackStatus(emojiPack.getStatus())
        .imageStatus(imageRef.getStatus())
        .ownerSub(emojiPack.getOwnerSub())
        .build();
  }

  public boolean isAvailableForOwnedReaction() {
    return EmojiImageStatus.APPROVED.equals(imageStatus)
        && (emojiPackStatus == EmojiPackStatus.ACTIVE || emojiPackStatus == EmojiPackStatus.ON_SALE
            || emojiPackStatus == EmojiPackStatus.SOLD_OUT || emojiPackStatus == EmojiPackStatus.SALE_ENDED);
  }

  public boolean isAvailableForReaction() {
    return EmojiPackStatus.ACTIVE.equals(emojiPackStatus)
        && EmojiImageStatus.APPROVED.equals(imageStatus);
  }
}
