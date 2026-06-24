package com.memecommerce.commerce.catalog.app.snapshot;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.memeemoji.port.usecase.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.product.port.export.snapshot.ProductSnapshot;

public class TargetSnapshotSupport {
  private TargetSnapshotSupport(){}

  public static void validate(
      ProductSnapshot productSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPackSnapshot memeEmojiPackSnapshot) {
    if(productSnapshot == null || emojiPackSnapshot == null || memeEmojiPackSnapshot == null) {
      throw new IllegalArgumentException("해당 Commerce Snapshot을 찾을 수 없습니다.");
    }
  }
}
