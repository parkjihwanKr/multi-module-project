package com.memecommerce.product.infra.export.mapper;

import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.infra.ddb.mapper.ProductItemMapper;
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
