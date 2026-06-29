package com.memecommerce.memeemoji.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMemeEmojiRequest {

  private final String sub;
  private final String id;

  @Builder
  private GetMemeEmojiRequest(String sub, String id){
    this.sub = sub;
    this.id = ValidationAssert.requireNonBlank("id", id);
  }

  public static GetMemeEmojiRequest of(String sub, String id){
    return GetMemeEmojiRequest.builder().sub(sub).id(id).build();
  }
}
