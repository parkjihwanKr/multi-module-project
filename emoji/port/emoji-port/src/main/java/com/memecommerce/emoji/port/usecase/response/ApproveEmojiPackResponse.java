package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ApproveEmojiPackResponse {
  private final String id;
  private final String status;
  private final String updatedAt;

  public static ApproveEmojiPackResponse from(EmojiPack emojiPack){
    return ApproveEmojiPackResponse.builder()
        .id(emojiPack.getId())
        .status(emojiPack.getStatus().getCode())
        .updatedAt(emojiPack.getUpdatedAt().toString())
        .build();
  }
}
