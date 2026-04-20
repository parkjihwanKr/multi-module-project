package com.memecommerce.product.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveRejectProductCommand {

  private final String sub;
  private final String id;

  @Builder
  private ApproveRejectProductCommand(String sub, String id){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
  }

  public static ApproveRejectProductCommand of(String sub, String id){
    return ApproveRejectProductCommand.builder()
        .sub(sub)
        .id(id)
        .build();
  }
}
