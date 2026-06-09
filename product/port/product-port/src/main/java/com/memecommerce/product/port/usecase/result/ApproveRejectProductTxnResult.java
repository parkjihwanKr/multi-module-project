package com.memecommerce.product.port.usecase.result;

import com.memecommerce.product.domain.entity.ProductStatus;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ApproveRejectProductTxnResult {

  private final String id;
  private final ProductStatus status;
  private final Instant updatedAt;

  @Builder
  private ApproveRejectProductTxnResult(
      String id, ProductStatus status, Instant updatedAt) {
    this.id = id;
    this.status = status;
    this.updatedAt = updatedAt;
  }

  public static ApproveRejectProductTxnResult of(
      String id, ProductStatus status, Instant updatedAt) {
    return ApproveRejectProductTxnResult.builder()
        .id(id)
        .status(status)
        .updatedAt(updatedAt)
        .build();
  }
}