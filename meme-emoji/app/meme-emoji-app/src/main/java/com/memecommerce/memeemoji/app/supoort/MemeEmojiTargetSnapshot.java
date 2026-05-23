package com.memecommerce.memeemoji.app.supoort;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class MemeEmojiTargetSnapshot {
  private final MemeSnapshot memeSnapshot;
  private final EmojiPackSnapshot emojiPackSnapshot;
  private final MemeEmoji memeEmoji;

  @Builder
  private MemeEmojiTargetSnapshot(
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmoji memeEmoji) {
    this.memeSnapshot = Objects.requireNonNull(memeSnapshot);
    this.emojiPackSnapshot = Objects.requireNonNull(emojiPackSnapshot);
    this.memeEmoji = Objects.requireNonNull(memeEmoji);
  }

  public static MemeEmojiTargetSnapshot of(
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmoji memeEmoji) {
    return MemeEmojiTargetSnapshot.builder()
        .memeSnapshot(memeSnapshot)
        .emojiPackSnapshot(emojiPackSnapshot)
        .memeEmoji(memeEmoji)
        .build();
  }
}
