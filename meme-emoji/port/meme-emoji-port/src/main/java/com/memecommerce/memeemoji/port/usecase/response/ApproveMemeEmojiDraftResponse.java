package com.memecommerce.memeemoji.port.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiDraftResponse {

  @Builder
  private ApproveMemeEmojiDraftResponse(){

  }

  public static ApproveMemeEmojiDraftResponse from(MemeEmojiPack memeEmojiPack){
    return ApproveMemeEmojiDraftResponse.builder().build();
  }
}
