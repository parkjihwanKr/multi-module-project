package com.memecommerce.user.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.contract.validator.UserInputValidator;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CheckNicknameRequest {
  private final String sub;
  private final String nickname;

  @Builder
  private CheckNicknameRequest(String sub, String nickname) {
    this.sub = ValidationAssert.requireNonNull("sub", sub);
    this.nickname = ValidationAssert.requireNonBlank(
        "nickname", UserInputValidator.normalizeNullableNickname(nickname));
  }

  public static CheckNicknameRequest of(String sub, String nickname) {
    return CheckNicknameRequest.builder()
        .sub(sub)
        .nickname(nickname)
        .build();
  }
}
