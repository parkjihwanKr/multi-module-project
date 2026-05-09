package com.memecommerce.product.port.usecase.response;

import com.memecommerce.product.port.usecase.request.RegisterHotDealProductRequest;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RegisterHotDealProductResponse {
  private final String productId;
  private final Instant hotDealStartAt;
  private final Instant hotDealEndAt;
  private final String status;

  public static RegisterHotDealProductResponse requested(RegisterHotDealProductRequest request) {
    return RegisterHotDealProductResponse.builder()
        .productId(request.getProductId())
        .hotDealStartAt(request.getHotDealStartAt())
        .hotDealEndAt(request.getHotDealEndAt())
        .status("REQUESTED")
        .build();
  }
}
