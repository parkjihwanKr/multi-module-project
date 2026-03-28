package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.emoji.domain.entity.Emoji;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchEmojiResponse {

  @Builder
  private PatchEmojiResponse(){

  }
  public static PatchEmojiResponse from(Emoji emoji){
    return PatchEmojiResponse.builder().build();
  }
}
