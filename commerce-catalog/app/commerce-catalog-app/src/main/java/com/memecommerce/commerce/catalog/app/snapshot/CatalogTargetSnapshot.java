package com.memecommerce.commerce.catalog.app.snapshot;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.memeemoji.port.usecase.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.product.port.export.snapshot.ProductSnapshot;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CatalogTargetSnapshot {
  private final String type;
  private final List<ProductSnapshot> productSnapshotList;
  private final List<EmojiPackSnapshot> emojiPackSnapshotList;
  private final List<MemeEmojiPackSnapshot> memeEmojiPackSnapshotList;

  @Builder
  public CatalogTargetSnapshot(
      String type,
      List<ProductSnapshot> productSnapshotList,
      List<EmojiPackSnapshot> emojiPackSnapshotList,
      List<MemeEmojiPackSnapshot> memeEmojiPackSnapshotList) {
    this.type = ValidationAssert.requireNonNull("type", type);
    this.productSnapshotList = productSnapshotList;
    this.emojiPackSnapshotList = emojiPackSnapshotList;
    this.memeEmojiPackSnapshotList = memeEmojiPackSnapshotList;
  }

  public static CatalogTargetSnapshot ofList(
      String type,
      List<ProductSnapshot> productSnapshotList,
      List<EmojiPackSnapshot> emojiPackSnapshotList,
      List<MemeEmojiPackSnapshot> memeEmojiPackSnapshotList) {
    return CatalogTargetSnapshot.builder()
        .type(type)
        .productSnapshotList(productSnapshotList)
        .emojiPackSnapshotList(emojiPackSnapshotList)
        .memeEmojiPackSnapshotList(memeEmojiPackSnapshotList)
        .build();
  }
}
