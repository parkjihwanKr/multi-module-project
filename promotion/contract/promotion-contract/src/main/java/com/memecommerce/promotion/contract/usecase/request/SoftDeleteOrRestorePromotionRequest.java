package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteOrRestorePromotionRequest {

  private final String sub;
  private final String id;
  private final boolean flags;

  @Builder
  private SoftDeleteOrRestorePromotionRequest(String sub, String id, boolean flags){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.flags = flags;
  }

  public static SoftDeleteOrRestorePromotionRequest of(
      String sub, String id, boolean flags){
    return SoftDeleteOrRestorePromotionRequest.builder()
        .sub(sub)
        .id(id)
        .flags(flags)
        .build();
  }
}
