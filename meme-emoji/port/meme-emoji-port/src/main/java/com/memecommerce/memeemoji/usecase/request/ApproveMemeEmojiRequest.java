package com.memecommerce.memeemoji.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiRequest {

  private final String sub;
  private final String id;

  @Builder
  private ApproveMemeEmojiRequest(String sub, String id){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
  }

  public static ApproveMemeEmojiRequest of(String sub, String id){
    return ApproveMemeEmojiRequest.builder()
        .sub(sub)
        .id(id)
        .build();
  }
}
