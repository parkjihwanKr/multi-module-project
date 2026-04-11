package com.memecommerce.memeemoji.usecase.request;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreateMemeEmojiRequest {

  public static CreateMemeEmojiRequest of(){
    return CreateMemeEmojiRequest.builder().build();
  }
}
