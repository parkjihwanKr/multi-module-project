package com.memecommerce.file.domain.key.strategy.emoji;

import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.key.strategy.utils.KeyStrategyUtils;

public class EmojiPublicImageKeyStrategy implements KeyStrategy {
  private static final String PUBLIC_ROOT = "public";
  private static final String EMOJIS_PREFIX = "emojis";

  @Override
  public String keyFor(String emojiId, String filename) {
    String ext = KeyStrategyUtils.extOf(filename);
    return "%s/%s/%s/%s/%s"
        .formatted(
            PUBLIC_ROOT,
            EMOJIS_PREFIX,
            emojiId,
            KeyStrategyUtils.ymPath(),
            KeyStrategyUtils.randName(ext));
  }

  @Override
  public String prefixFor(String emojiId) {
    return "%s/%s/%s/"
        .formatted(
            PUBLIC_ROOT,
            EMOJIS_PREFIX,
            emojiId);
  }

  @Override
  public boolean isPublic() {
    return true;
  }
}