package com.memecommerce.memeemoji.port.usecase.response;

import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.port.usecase.result.ApproveMemeEmojiTxnResult;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiFinalResponse {
  private final String id;
  private final String status;
  private final String updatedAt;

  @Builder
  private ApproveMemeEmojiFinalResponse(String id, String status, String updatedAt) {
    this.id = id;
    this.status = status;
    this.updatedAt = updatedAt;
  }

  public static ApproveMemeEmojiFinalResponse from(MemeEmojiPack memeEmojiPack) {
    return ApproveMemeEmojiFinalResponse.builder()
        .id(memeEmojiPack.getId())
        .status(memeEmojiPack.getStatus().getCode())
        .updatedAt(UseCaseSupport.isoInstant(memeEmojiPack.getUpdatedAt()))
        .build();
  }

  public static ApproveMemeEmojiFinalResponse from(ApproveMemeEmojiTxnResult result) {
    return ApproveMemeEmojiFinalResponse.builder()
        .id(result.getId())
        .status(result.getStatus().getCode())
        .updatedAt(UseCaseSupport.isoInstant(result.getUpdatedAt()))
        .build();
  }
}
