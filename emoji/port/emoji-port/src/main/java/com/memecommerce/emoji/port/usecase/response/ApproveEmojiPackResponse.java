package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.emoji.port.usecase.result.ApproveEmojiTxnResult;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ApproveEmojiPackResponse {
  private final String id;
  private final String status;
  private final String updatedAt;

  public static ApproveEmojiPackResponse from(ApproveEmojiTxnResult result){
    return ApproveEmojiPackResponse.builder()
        .id(result.getId())
        .status(result.getStatus().getCode())
        .updatedAt(result.getUpdatedAt().toString())
        .build();
  }
}
