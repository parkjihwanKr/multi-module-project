package com.memecommerce.reaction.app.support;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackImageSnapshot;
import com.memecommerce.memeemoji.port.usecase.snapshot.MemeEmojiPackSnapshot;

public final class ReactionEmojiSnapshots {

  private final MemeEmojiPackSnapshot memeEmojiPackSnapshot;
  private final EmojiPackImageSnapshot emojiImageSnapshot;

  private ReactionEmojiSnapshots(
      MemeEmojiPackSnapshot memeEmojiPackSnapshot,
      EmojiPackImageSnapshot emojiImageSnapshot) {
    this.memeEmojiPackSnapshot = memeEmojiPackSnapshot;
    this.emojiImageSnapshot = emojiImageSnapshot;
  }

  public static ReactionEmojiSnapshots memeEmoji(MemeEmojiPackSnapshot memeEmojiPackSnapshot) {
    return new ReactionEmojiSnapshots(memeEmojiPackSnapshot, null);
  }

  public static ReactionEmojiSnapshots emojiImage(EmojiPackImageSnapshot emojiImageSnapshot) {
    return new ReactionEmojiSnapshots(null, emojiImageSnapshot);
  }

  public MemeEmojiPackSnapshot getMemeEmojiSnapshot() {
    return memeEmojiPackSnapshot;
  }

  public EmojiPackImageSnapshot getEmojiImageSnapshot() {
    return emojiImageSnapshot;
  }
}