package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteEmojiPackRequest {

  private final String id;
  private final String sub;
  private final boolean flags;

  @Builder
  private SoftDeleteEmojiPackRequest(String id, String sub, boolean flags){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.flags = flags;
  }

  public static SoftDeleteEmojiPackRequest of(String id, String sub, boolean flags){
    return SoftDeleteEmojiPackRequest.builder()
        .id(id)
        .sub(sub)
        .flags(flags)
        .build();
  }
}
