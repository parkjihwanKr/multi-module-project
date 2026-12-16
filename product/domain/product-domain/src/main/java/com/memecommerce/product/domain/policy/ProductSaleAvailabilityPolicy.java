package com.memecommerce.product.domain.policy;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import java.time.Instant;

public final class ProductSaleAvailabilityPolicy {
  private ProductSaleAvailabilityPolicy() {}

  public static boolean isSaleAvailable(Product product, Instant now) {
    if (product == null || now == null || !isApprovedForSale(product.getStatus())) {
      return false;
    }
    Instant saleStartAt = product.getSaleStartAt();
    Instant saleEndAt = product.getSaleEndAt();
    return saleStartAt != null
        && saleEndAt != null
        && !now.isBefore(saleStartAt)
        && now.isBefore(saleEndAt);
  }

  private static boolean isApprovedForSale(ProductStatus status) {
    return status == ProductStatus.ACTIVE || status == ProductStatus.ON_SALE;
  }
}
