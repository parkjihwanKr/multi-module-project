package com.memecommerce.mypage.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetMyPageRequest {
  private final String sub;

  @Builder
  public GetMyPageRequest(String sub) {
    ValidationAssert.requireNonBlank("sub", sub);
    this.sub = sub;
  }

  public static GetMyPageRequest of(String sub) {
    return new GetMyPageRequest(sub);
  }
}
