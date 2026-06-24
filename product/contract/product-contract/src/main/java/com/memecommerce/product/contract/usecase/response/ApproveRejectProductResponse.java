package com.memecommerce.product.contract.usecase.response;

import com.memecommerce.product.domain.entity.ProductStatus;
import java.time.Instant;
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
      String id, ProductStatus status, Instant updatedAt, String message){
    this.id = id;
    this.status = status.getCode();
    this.updatedAt = ProductResponseSupport.isoInstant(updatedAt);
    this.message = message;
  }

  public static ApproveRejectProductResponse from(
      String id, ProductStatus status, Instant updatedAt, boolean flags){
    String message = flags ? "해당 상품 판매를 승인하였습니다. " : "해당 상품 판매를 거절하였습니다.";
    return ApproveRejectProductResponse.builder()
        .id(id)
        .status(status)
        .updatedAt(updatedAt)
        .message(message)
        .build();
  }

}
