package com.memecommerce.user.port.usecase.general.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchUserRoleCommand {

  private final String sub;
  private final String role;

  @Builder
  private PatchUserRoleCommand(String sub, String role){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = ValidationAssert.requireNonBlank("role", role);
  }

  public static PatchUserRoleCommand of(String sub, String role){
    return PatchUserRoleCommand.builder()
        .sub(sub)
        .role(role)
        .build();
  }
}
