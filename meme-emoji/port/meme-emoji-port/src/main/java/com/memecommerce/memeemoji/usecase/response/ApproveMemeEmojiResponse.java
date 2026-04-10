package com.memecommerce.memeemoji.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiResponse {

  @Builder
  private ApproveMemeEmojiResponse(){

  }

  public static ApproveMemeEmojiResponse from(MemeEmoji memeEmoji){
    return ApproveMemeEmojiResponse.builder().build();
  }
}
