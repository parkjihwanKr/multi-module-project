package com.memecommerce.memeemoji.port.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiFinalResponse {

  @Builder
  private ApproveMemeEmojiFinalResponse() {}

  public static ApproveMemeEmojiFinalResponse from(MemeEmojiPack memeEmojiPack) {
    return ApproveMemeEmojiFinalResponse.builder().build();
  }
}
