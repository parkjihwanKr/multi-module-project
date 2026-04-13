package com.memecommerce.memeemoji.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiFinalRequest {
  private final String sub;
  private final String id;
  private final String reason;

  @Builder
  private RejectMemeEmojiFinalRequest(String sub, String id, String reason) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.reason = ValidationAssert.requireNonBlank("reason", reason);
  }

  public static RejectMemeEmojiFinalRequest of(String sub, String id, String reason) {
    return RejectMemeEmojiFinalRequest.builder()
        .sub(sub)
        .id(id)
        .reason(reason)
        .build();
  }
}
