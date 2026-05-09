package com.memecommerce.product.port.usecase.response;

import com.memecommerce.product.port.usecase.request.PatchHotDealProductRequest;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PatchHotDealProductResponse {
  private final String productId;
  private final Instant hotDealStartAt;
  private final Instant hotDealEndAt;
  private final String status;

  public static PatchHotDealProductResponse requested(PatchHotDealProductRequest request) {
    return PatchHotDealProductResponse.builder()
        .productId(request.getProductId())
        .hotDealStartAt(request.getHotDealStartAt())
        .hotDealEndAt(request.getHotDealEndAt())
        .status("REQUESTED")
        .build();
  }
}
