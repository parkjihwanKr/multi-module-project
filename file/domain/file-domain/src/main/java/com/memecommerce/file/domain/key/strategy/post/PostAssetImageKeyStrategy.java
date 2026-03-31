package com.memecommerce.file.domain.key.strategy.post;

import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.key.strategy.utils.KeyStrategyUtils;

public class PostAssetImageKeyStrategy implements KeyStrategy {
  private static final String PUBLIC_ROOT = "public";
  private static final String POSTS_PREFIX = "posts";
  private static final String ASSETS_PREFIX = "assets";
  private static final String IMAGES_PREFIX = "images";

  @Override
  public String keyFor(String postId, String filename) {
    String ext = KeyStrategyUtils.extOf(filename);
    return "%s/%s/%s/%s/%s/%s/%s"
        .formatted(
            PUBLIC_ROOT,
            POSTS_PREFIX,
            postId,
            ASSETS_PREFIX,
            IMAGES_PREFIX,
            KeyStrategyUtils.ymPath(),
            KeyStrategyUtils.randName(ext));
  }

  @Override
  public String prefixFor(String postId) {
    return "%s/%s/%s/%s/%s/"
        .formatted(
            PUBLIC_ROOT,
            POSTS_PREFIX,
            postId,
            ASSETS_PREFIX,
            IMAGES_PREFIX);
  }

  @Override
  public boolean isPublic() {
    return true;
  }
}