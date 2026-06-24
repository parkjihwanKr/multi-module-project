package com.memecommerce.user.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.contract.validator.UserInputValidator;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CheckNicknameRequest {
  private final String sub;
  private final String id;
  private final String nickname;

  @Builder
  private CheckNicknameRequest(String sub, String id, String nickname) {
    this.sub = ValidationAssert.requireNonNull("sub", sub);
    this.id = ValidationAssert.requireNonNull("id", id);
    this.nickname = ValidationAssert.requireNonBlank(
        "nickname", UserInputValidator.normalizeNullableNickname(nickname));
  }

  public static CheckNicknameRequest of(String sub, String id, String nickname) {
    return CheckNicknameRequest.builder()
        .sub(sub)
        .id(id)
        .nickname(nickname)
        .build();
  }
}
