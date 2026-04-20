package com.memecommerce.product.port.usecase.response;

import com.memecommerce.product.domain.entity.Product;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveRejectProductResponse {
  private final String id;
  private final String status;
  private final String updatedAt;
  private final String message;

  @Builder
  private ApproveRejectProductResponse(
      String id, String status, Instant updatedAt, String message){
    this.id = id;
    this.status = status;
    this.updatedAt = toIsoInstantString(updatedAt);
    this.message = message;
  }

  public static ApproveRejectProductResponse from(Product product, boolean flags){
    String message = flags ? "해당 상품 판매를 승인하였습니다. " : "해당 상품 판매를 거절하였습니다.";
    return ApproveRejectProductResponse.builder()
        .id(product.getId())
        .status(product.getStatus() == null ? null : product.getStatus().getCode())
        .updatedAt(product.getUpdatedAt())
        .message(message)
        .build();
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}
