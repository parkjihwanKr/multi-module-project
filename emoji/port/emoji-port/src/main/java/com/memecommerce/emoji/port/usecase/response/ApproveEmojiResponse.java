package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.emoji.domain.entity.Emoji;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ApproveEmojiResponse {
  private final String id;
  private final String status;
  private final String updatedAt;

  public static ApproveEmojiResponse from(Emoji emoji){
    return ApproveEmojiResponse.builder()
        .id(emoji.getId())
        .status(emoji.getStatus().getCode())
        .updatedAt(emoji.getUpdatedAt().toString())
        .build();
  }
}
