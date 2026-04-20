package com.memecommerce.product.port.usecase.response;

import com.memecommerce.product.domain.entity.Product;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectProductResponse {
  private final String id;
  private final String status;
  private final Instant updatedAt;

  @Builder
  private RejectProductResponse(String id, String status, Instant updatedAt) {
    this.id = id;
    this.status = status;
    this.updatedAt = updatedAt;
  }

  public static RejectProductResponse from(Product product) {
    return RejectProductResponse.builder()
        .id(product.getId())
        .status(product.getStatus() == null ? null : product.getStatus().getCode())
        .updatedAt(product.getUpdatedAt())
        .build();
  }
}
