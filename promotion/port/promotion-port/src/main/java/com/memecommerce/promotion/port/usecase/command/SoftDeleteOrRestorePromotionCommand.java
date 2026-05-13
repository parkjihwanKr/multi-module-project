package com.memecommerce.promotion.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.promotion.port.usecase.request.SoftDeleteOrRestorePromotionRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteOrRestorePromotionCommand {
  private final String sub;
  private final String id;
  private final boolean flags;

  @Builder
  private SoftDeleteOrRestorePromotionCommand(String sub, String id, boolean flags){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.flags = flags;
  }

  public static SoftDeleteOrRestorePromotionCommand from(
      SoftDeleteOrRestorePromotionRequest request){
    return SoftDeleteOrRestorePromotionCommand.builder()
        .sub(request.getSub())
        .id(request.getId())
        .flags(request.isFlags())
        .build();
  }
}
