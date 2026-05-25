package com.memecommerce.memeemoji.port.usecase.snapshot;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRefStatus;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class MemeEmojiImageSnapshot {
  private final String id;
  private final String MemeEmojiPackId;
  private final String MemeEmojiPackName;
  private final String imageKey;
  private final MemeEmojiPackStatus memeEmojiPackStatus;
  private final MemeEmojiImageRefStatus imageStatus;
  private final String ownerSub;

  @Builder
  private MemeEmojiImageSnapshot(
      String id, String memeEmojiPackId, String memeEmojiPackName,
      String imageKey, MemeEmojiPackStatus memeEmojiPackStatus,
      MemeEmojiImageRefStatus imageStatus, String ownerSub) {
    this.id = id;
    this.MemeEmojiPackId = memeEmojiPackId;
    this.MemeEmojiPackName = memeEmojiPackName;
    this.imageKey = imageKey;
    this.memeEmojiPackStatus = memeEmojiPackStatus;
    this.imageStatus = imageStatus;
    this.ownerSub = ownerSub;
  }

  public static MemeEmojiImageSnapshot from(
      MemeEmojiPack memeEmojiPack, MemeEmojiImageRef imageRef) {
    return MemeEmojiImageSnapshot.builder()
        .id(imageRef.getFileId())
        .memeEmojiPackId(memeEmojiPack.getId())
        .memeEmojiPackName(memeEmojiPack.getName())
        .imageKey(imageRef.getKey())
        .memeEmojiPackStatus(memeEmojiPack.getStatus())
        .imageStatus(imageRef.getStatus())
        .ownerSub(memeEmojiPack.getOwnerSub())
        .build();
  }

  public boolean isAvailableForReaction() {
    return MemeEmojiPackStatus.ACTIVE.equals(memeEmojiPackStatus)
        && MemeEmojiImageRefStatus.APPROVED.equals(imageStatus);
  }
}
