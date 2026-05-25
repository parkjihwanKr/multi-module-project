package com.memecommerce.memeemoji.port.usecase.snapshot;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class MemeEmojiImageSummarySnapshot {
  private final String id;
  private final String name;
  private final String imageKey;

  @Builder
  private MemeEmojiImageSummarySnapshot(String id, String name, String imageKey) {
    this.id = id;
    this.name = name;
    this.imageKey = imageKey;
  }

  public static MemeEmojiImageSummarySnapshot of(String id, String name, String imageKey) {
    return MemeEmojiImageSummarySnapshot.builder()
        .id(id)
        .name(name)
        .imageKey(imageKey)
        .build();
  }

  public static List<MemeEmojiImageSummarySnapshot> listOf(
      List<MemeEmojiPack> memeEmojiPacks){
    return memeEmojiPacks.stream().map(MemeEmojiImageSummarySnapshot::of).toList();
  }

  public static MemeEmojiImageSummarySnapshot of(MemeEmojiPack memeEmojiPack){
    MemeEmojiImageRef primaryImageRef = memeEmojiPack.getPrimaryImageRef();

    return MemeEmojiImageSummarySnapshot.builder()
        .id(memeEmojiPack.getId())
        .name(memeEmojiPack.getName())
        .imageKey(primaryImageRef == null ? null : primaryImageRef.getKey())
        .build();
  }
}
