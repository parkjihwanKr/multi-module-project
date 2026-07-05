package com.memecommerce.promotion.contract.usecase.request;

import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPromotionPerformanceRequest {
  private final String sub;
  private final String id;

  @Builder
  private GetPromotionPerformanceRequest(String sub, String id) {
    this.sub = sub;
    this.id = id;
  }

  public static GetPromotionPerformanceRequest of(String sub, String id){
    return GetPromotionPerformanceRequest.builder()
        .sub(sub)
        .id(id)
        .build();
  }
}
