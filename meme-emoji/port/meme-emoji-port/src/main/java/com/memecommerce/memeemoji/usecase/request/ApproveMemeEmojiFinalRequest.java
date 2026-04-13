package com.memecommerce.memeemoji.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiFinalRequest {
  private final String sub;
  private final String id;

  @Builder
  private ApproveMemeEmojiFinalRequest(String sub, String id) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
  }

  public static ApproveMemeEmojiFinalRequest of(String sub, String id) {
    return ApproveMemeEmojiFinalRequest.builder()
        .sub(sub)
        .id(id)
        .build();
  }
}
