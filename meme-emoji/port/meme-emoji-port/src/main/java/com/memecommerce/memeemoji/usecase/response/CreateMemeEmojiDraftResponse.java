package com.memecommerce.memeemoji.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreateMemeEmojiDraftResponse {

  public static CreateMemeEmojiDraftResponse from(MemeEmoji memeEmoji){
    return CreateMemeEmojiDraftResponse.builder().build();
  }
}
