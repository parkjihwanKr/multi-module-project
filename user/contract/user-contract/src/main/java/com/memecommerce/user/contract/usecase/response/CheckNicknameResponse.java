package com.memecommerce.user.contract.usecase.response;

import lombok.Getter;

@Getter
public class CheckNicknameResponse {
  private final String nickname;
  private final Boolean available;

  private CheckNicknameResponse(String nickname, Boolean available) {
    this.nickname = nickname;
    this.available = available;
  }

  public static CheckNicknameResponse from(String nickname) {
    return new CheckNicknameResponse(nickname, true);
  }
}
