package com.memecommerce.memeemoji.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiDraftResponse {

  @Builder
  private ApproveMemeEmojiDraftResponse(){

  }

  public static ApproveMemeEmojiDraftResponse from(MemeEmoji memeEmoji){
    return ApproveMemeEmojiDraftResponse.builder().build();
  }
}
