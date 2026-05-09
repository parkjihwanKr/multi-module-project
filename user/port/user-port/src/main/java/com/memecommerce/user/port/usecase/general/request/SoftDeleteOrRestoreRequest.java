package com.memecommerce.user.port.usecase.general.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteOrRestoreRequest {

  private final String sub;
  private final boolean flags;

  @Builder
  private SoftDeleteOrRestoreRequest(String sub, boolean flags){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.flags = flags;
  }

  public static SoftDeleteOrRestoreRequest of(String sub, boolean flags){
    return SoftDeleteOrRestoreRequest.builder()
        .sub(sub)
        .flags(flags)
        .build();
  }
}
