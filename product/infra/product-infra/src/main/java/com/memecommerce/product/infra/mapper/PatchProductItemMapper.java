package com.memecommerce.product.infra.mapper;

import com.memecommerce.product.domain.entity.ProductStatus;
import java.time.Instant;

public class PatchProductItemMapper extends ProductItemMapper {

  private PatchProductItemMapper() {}

  public static String getStatusCreatedAt(ProductStatus status, Instant now) {
    return statusCreatedAt(status, now);
  }

  private static String statusCreatedAt(ProductStatus status, Instant now) {
    return status.getCode() + "#" + now.toEpochMilli();
  }
}
