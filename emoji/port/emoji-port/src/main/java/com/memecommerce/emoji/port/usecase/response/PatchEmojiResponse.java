package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchEmojiResponse {

  @Builder
  private PatchEmojiResponse(){

  }
  public static PatchEmojiResponse from(EmojiPack emojiPack){
    return PatchEmojiResponse.builder().build();
  }
}
