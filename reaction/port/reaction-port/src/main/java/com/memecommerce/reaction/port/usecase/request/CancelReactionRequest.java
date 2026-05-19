package com.memecommerce.reaction.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CancelReactionRequest {
  private final String sub;
  private final String id;

  @Builder
  private CancelReactionRequest(
      String sub, String id) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
  }

  public static CancelReactionRequest of(String sub, String id) {
    return CancelReactionRequest.builder()
        .sub(sub)
        .id(id)
        .build();
  }
}
