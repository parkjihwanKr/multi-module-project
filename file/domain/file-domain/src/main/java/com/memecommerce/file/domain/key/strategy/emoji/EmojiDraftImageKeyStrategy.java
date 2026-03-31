package com.memecommerce.file.domain.key.strategy.emoji;

import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.key.strategy.utils.KeyStrategyUtils;

public class EmojiDraftImageKeyStrategy implements KeyStrategy {
  private static final String PRIVATE_ROOT = "private";
  private static final String USERS_PREFIX = "users";
  private static final String EMOJIS_PREFIX = "emojis";
  private static final String DRAFTS_PREFIX = "drafts";

  @Override
  public String keyFor(String pubId, String filename) {
    String ext = KeyStrategyUtils.extOf(filename);
    return "%s/%s/%s/%s/%s/%s"
        .formatted(
            PRIVATE_ROOT,
            USERS_PREFIX,
            pubId,
            EMOJIS_PREFIX,
            DRAFTS_PREFIX + "/" + KeyStrategyUtils.ymPath(),
            KeyStrategyUtils.randName(ext));
  }

  @Override
  public String prefixFor(String pubId) {
    return "%s/%s/%s/%s/%s/"
        .formatted(
            PRIVATE_ROOT,
            USERS_PREFIX,
            pubId,
            EMOJIS_PREFIX,
            DRAFTS_PREFIX);
  }

  @Override
  public boolean isPublic() {
    return false;
  }
}