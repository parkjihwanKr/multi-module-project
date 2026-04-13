package com.memecommerce.memeemoji.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiFinalResponse {

  @Builder
  private ApproveMemeEmojiFinalResponse() {}

  public static ApproveMemeEmojiFinalResponse from(MemeEmoji memeEmoji) {
    return ApproveMemeEmojiFinalResponse.builder().build();
  }
}
