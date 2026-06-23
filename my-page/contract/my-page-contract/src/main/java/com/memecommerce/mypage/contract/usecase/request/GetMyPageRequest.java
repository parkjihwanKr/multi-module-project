package com.memecommerce.mypage.contract.usecase.request;

import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyPageRequest {
  private final String sub;

  @Builder
  public GetMyPageRequest(String sub) {
    this.sub = sub;
  }
}
