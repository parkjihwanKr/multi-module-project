package com.memecommerce.reaction.app.support;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackImageSnapshot;
import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiSnapshot;

public final class ReactionEmojiSnapshots {

  private final MemeEmojiSnapshot memeEmojiSnapshot;
  private final EmojiPackImageSnapshot emojiImageSnapshot;

  private ReactionEmojiSnapshots(
      MemeEmojiSnapshot memeEmojiSnapshot,
      EmojiPackImageSnapshot emojiImageSnapshot) {
    this.memeEmojiSnapshot = memeEmojiSnapshot;
    this.emojiImageSnapshot = emojiImageSnapshot;
  }

  public static ReactionEmojiSnapshots memeEmoji(MemeEmojiSnapshot memeEmojiSnapshot) {
    return new ReactionEmojiSnapshots(memeEmojiSnapshot, null);
  }

  public static ReactionEmojiSnapshots emojiImage(EmojiPackImageSnapshot emojiImageSnapshot) {
    return new ReactionEmojiSnapshots(null, emojiImageSnapshot);
  }

  public MemeEmojiSnapshot getMemeEmojiSnapshot() {
    return memeEmojiSnapshot;
  }

  public EmojiPackImageSnapshot getEmojiImageSnapshot() {
    return emojiImageSnapshot;
  }
}