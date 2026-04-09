package com.memecommerce.memeemoji.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreateMemeEmojiResponse {

  public static CreateMemeEmojiResponse from(MemeEmoji memeEmoji){
    return CreateMemeEmojiResponse.builder().build();
  }
}
