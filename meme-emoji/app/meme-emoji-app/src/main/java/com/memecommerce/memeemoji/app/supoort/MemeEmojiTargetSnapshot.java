package com.memecommerce.memeemoji.app.supoort;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class MemeEmojiTargetSnapshot {
  private final MemeSnapshot memeSnapshot;
  private final EmojiPackSnapshot emojiPackSnapshot;
  private final MemeEmojiPack memeEmojiPack;

  @Builder
  private MemeEmojiTargetSnapshot(
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack) {
    this.memeSnapshot = Objects.requireNonNull(memeSnapshot);
    this.emojiPackSnapshot = Objects.requireNonNull(emojiPackSnapshot);
    this.memeEmojiPack = Objects.requireNonNull(memeEmojiPack);
  }

  public static MemeEmojiTargetSnapshot of(
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack) {
    return MemeEmojiTargetSnapshot.builder()
        .memeSnapshot(memeSnapshot)
        .emojiPackSnapshot(emojiPackSnapshot)
        .memeEmojiPack(memeEmojiPack)
        .build();
  }
}
