package com.memecommerce.file.domain.key.strategy.user;

import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.key.strategy.utils.KeyStrategyUtils;

public class ProfileImageKeyStrategy implements KeyStrategy {
  private static final String PUBLIC_ROOT = "public";
  private static final String USERS_PREFIX = "users";
  private static final String PROFILE_PREFIX = "profile";

  @Override
  public String keyFor(String pubId, String filename) {
    String ext = KeyStrategyUtils.extOf(filename);
    return "%s/%s/%s/%s/%s"
        .formatted(
            PUBLIC_ROOT,
            USERS_PREFIX,
            pubId,
            PROFILE_PREFIX,
            KeyStrategyUtils.randName(ext));
  }

  @Override
  public String prefixFor(String pubId) {
    return "%s/%s/%s/%s/"
        .formatted(
            PUBLIC_ROOT,
            USERS_PREFIX,
            pubId,
            PROFILE_PREFIX);
  }

  @Override
  public boolean isPublic() {
    return true;
  }
}