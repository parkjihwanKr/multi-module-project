package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveEmojiPackRequest {
  private final String id;
  private final String sub;
  @Builder
  private ApproveEmojiPackRequest(String id, String sub){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
  }

  public static ApproveEmojiPackRequest of(String id, String sub){
    return ApproveEmojiPackRequest.builder()
        .id(id)
        .sub(sub)
        .build();
  }
}
