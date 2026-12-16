package com.memecommerce.user.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Getter;

@Getter
public final class UpdateVerifiedUserEmailCommand {
  private final String sub;
  private final String email;
  private final long expectedVer;
  private UpdateVerifiedUserEmailCommand(String sub, String email, long expectedVer) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.email = ValidationAssert.requireNonBlank("email", email);
    if (expectedVer < 0) throw new IllegalArgumentException("회원 버전은 0 이상이어야 합니다.");
    this.expectedVer = expectedVer;
  }
  public static UpdateVerifiedUserEmailCommand of(String sub, String email, long expectedVer) {
    return new UpdateVerifiedUserEmailCommand(sub, email, expectedVer);
  }
}
