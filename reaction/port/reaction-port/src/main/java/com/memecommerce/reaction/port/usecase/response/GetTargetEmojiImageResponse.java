package com.memecommerce.reaction.port.usecase.response;

import lombok.Builder;
import lombok.Getter;

@Getter
public class GetTargetEmojiImageResponse {
  private final String id;
  private final String imageKey;

  @Builder
  private GetTargetEmojiImageResponse(String id, String imageKey) {
    this.id = id;
    this.imageKey = imageKey;
  }

  public static GetTargetEmojiImageResponse of(){
    return GetTargetEmojiImageResponse.builder().build();
  }

  public static GetTargetEmojiImageResponse from(){
    return GetTargetEmojiImageResponse.builder().build();
  }
}
