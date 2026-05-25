package com.memecommerce.memeemoji.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeEmojiFinalImageResponse {
  private final String id;
  private final MemeEmojiStatus status;

  @Builder
  private PatchMemeEmojiFinalImageResponse(String id, MemeEmojiStatus status) {
    this.id = id;
    this.status = status;
  }

  public static PatchMemeEmojiFinalImageResponse from(MemeEmojiPack memeEmojiPack) {
    return PatchMemeEmojiFinalImageResponse.builder()
        .id(memeEmojiPack.getId())
        .status(memeEmojiPack.getStatus())
        .build();
  }
}
