package com.memecommerce.file.domain.key.strategy.product;

import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.key.strategy.utils.KeyStrategyUtils;

public class ProductImageKeyStrategy implements KeyStrategy {
  private static final String PUBLIC_ROOT = "public";
  private static final String PRODUCTS_PREFIX = "products";
  private static final String IMAGES_PREFIX = "images";

  private final String productName;

  public ProductImageKeyStrategy(String productName) {
    this.productName = productName;
  }

  @Override
  public String keyFor(String productId, String filename) {
    String ext = KeyStrategyUtils.extOf(filename);
    return "%s/%s/%s/%s/%s/%s"
        .formatted(
            PUBLIC_ROOT,
            PRODUCTS_PREFIX,
            productId,
            IMAGES_PREFIX,
            KeyStrategyUtils.ymPath(),
            KeyStrategyUtils.randName(ext));
  }

  @Override
  public String prefixFor(String productId) {
    return "%s/%s/%s/%s/"
        .formatted(
            PUBLIC_ROOT,
            PRODUCTS_PREFIX,
            productId,
            IMAGES_PREFIX);
  }

  @Override
  public boolean isPublic() {
    return true;
  }

  public String getProductName() {
    return productName;
  }
}