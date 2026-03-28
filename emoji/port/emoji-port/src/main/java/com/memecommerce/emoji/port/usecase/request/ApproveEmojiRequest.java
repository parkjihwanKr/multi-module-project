package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveEmojiRequest {
  private final String id;
  private final String sub;
  @Builder
  private ApproveEmojiRequest(String id, String sub){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
  }

  public static ApproveEmojiRequest of(String id, String sub){
    return ApproveEmojiRequest.builder()
        .id(id)
        .sub(sub)
        .build();
  }
}
