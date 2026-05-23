package com.memecommerce.memeemoji.usecase.snapshot;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class MemeEmojiSnapshot {

  private final String id;
  private final String emojiId;
  private final String name;
  private final String description;
  private final List<MemeEmojiImageRef> memeEmojiImageRefs;
  private final String primaryImageKey;

  @Builder
  private MemeEmojiSnapshot(
      String id,
      String emojiId,
      String name,
      String description,
      List<MemeEmojiImageRef> memeEmojiImageRefs,
      String primaryImageKey) {
    this.id = id;
    this.emojiId = emojiId;
    this.name = name;
    this.description = description;
    this.memeEmojiImageRefs =
        memeEmojiImageRefs == null ? List.of() : List.copyOf(memeEmojiImageRefs);
    this.primaryImageKey = primaryImageKey;
  }
  
  public static MemeEmojiSnapshot from(MemeEmoji memeEmoji){
    MemeEmojiImageRef primaryImageRef = memeEmoji.getPrimaryImageRef();

    return MemeEmojiSnapshot.builder()
        .id(memeEmoji.getId())
        .emojiId(memeEmoji.getEmojiId())
        .name(memeEmoji.getName())
        .description(memeEmoji.getDescription())
        .memeEmojiImageRefs(memeEmoji.getMemeEmojiImageRefs())
        .primaryImageKey(primaryImageRef == null ? null : primaryImageRef.getKey())
        .build();
  }
}
