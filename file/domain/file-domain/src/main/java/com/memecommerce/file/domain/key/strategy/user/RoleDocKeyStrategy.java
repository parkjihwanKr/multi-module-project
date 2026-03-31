package com.memecommerce.file.domain.key.strategy.user;

import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.key.strategy.utils.KeyStrategyUtils;

public class RoleDocKeyStrategy implements KeyStrategy {
  private static final String PRIVATE_ROOT = "private";
  private static final String USERS_PREFIX = "users";
  private static final String ROLES_PREFIX = "roles";
  private static final String CREDENTIALS_PREFIX = "credentials";

  @Override
  public String keyFor(String pubId, String filename) {
    String ext = KeyStrategyUtils.extOf(filename);
    return "%s/%s/%s/%s/%s/%s/%s"
        .formatted(
            PRIVATE_ROOT,
            USERS_PREFIX,
            pubId,
            ROLES_PREFIX,
            CREDENTIALS_PREFIX,
            KeyStrategyUtils.ymPath(),
            KeyStrategyUtils.randName(ext));
  }

  @Override
  public String prefixFor(String pubId) {
    return "%s/%s/%s/%s/%s/"
        .formatted(
            PRIVATE_ROOT,
            USERS_PREFIX,
            pubId,
            ROLES_PREFIX,
            CREDENTIALS_PREFIX);
  }

  @Override
  public boolean isPublic() {
    return false;
  }
}