package com.memecommerce.file.domain.key.strategy.product;

import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.key.strategy.utils.KeyStrategyUtils;

public class ProductCertKeyStrategy implements KeyStrategy {
  private static final String PRIVATE_ROOT = "private";
  private static final String PRODUCTS_PREFIX = "products";
  private static final String CERTS_PREFIX = "certs";

  private final String productName;

  public ProductCertKeyStrategy(String productName) {
    this.productName = productName;
  }

  @Override
  public String keyFor(String productId, String filename) {
    String ext = KeyStrategyUtils.extOf(filename);
    return "%s/%s/%s/%s/%s/%s"
        .formatted(
            PRIVATE_ROOT,
            PRODUCTS_PREFIX,
            productId,
            CERTS_PREFIX,
            KeyStrategyUtils.ymPath(),
            KeyStrategyUtils.randName(ext));
  }

  @Override
  public String prefixFor(String productId) {
    return "%s/%s/%s/%s/"
        .formatted(
            PRIVATE_ROOT,
            PRODUCTS_PREFIX,
            productId,
            CERTS_PREFIX);
  }

  @Override
  public boolean isPublic() {
    return false;
  }

  public String getProductName() {
    return productName;
  }
}