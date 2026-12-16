package com.memecommerce.memeemoji.port.export.snapshot;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class MemeEmojiPackSnapshot {

  private final String id;
  private final String emojiId;
  private final String name;
  private final String description;
  private final List<MemeEmojiImageRef> memeEmojiImageRefs;
  private final String primaryImageKey;
  private final BigDecimal price;
  private final String ownerSub;

  public List<String> getImageKeys() {
    return memeEmojiImageRefs.stream()
        .map(MemeEmojiImageRef::getKey)
        .filter(key -> key != null && !key.isBlank())
        .toList();
  }

  @Builder
  private MemeEmojiPackSnapshot(
      String id,
      String emojiId,
      String name,
      String description,
      List<MemeEmojiImageRef> memeEmojiImageRefs,
      String primaryImageKey,
      BigDecimal price,
      String ownerSub) {
    this.id = id;
    this.emojiId = emojiId;
    this.name = name;
    this.description = description;
    this.memeEmojiImageRefs =
        memeEmojiImageRefs == null ? List.of() : List.copyOf(memeEmojiImageRefs);
    this.primaryImageKey = primaryImageKey;
    this.price = price;
    this.ownerSub = ownerSub;
  }
  
  public static MemeEmojiPackSnapshot from(MemeEmojiPack memeEmojiPack){
    MemeEmojiImageRef primaryImageRef = memeEmojiPack.getPrimaryImageRef();

    return MemeEmojiPackSnapshot.builder()
        .id(memeEmojiPack.getId())
        .emojiId(memeEmojiPack.getEmojiId())
        .name(memeEmojiPack.getName())
        .description(memeEmojiPack.getDescription())
        .memeEmojiImageRefs(memeEmojiPack.getMemeEmojiImageRefs())
        .primaryImageKey(primaryImageRef == null ? null : primaryImageRef.getKey())
        .price(memeEmojiPack.getPrice())
        .ownerSub(memeEmojiPack.getOwnerSub())
        .build();
  }
}
