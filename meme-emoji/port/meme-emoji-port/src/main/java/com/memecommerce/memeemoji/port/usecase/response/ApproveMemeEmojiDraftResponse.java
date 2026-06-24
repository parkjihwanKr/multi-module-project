package com.memecommerce.memeemoji.port.usecase.response;

import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.port.usecase.result.ApproveMemeEmojiTxnResult;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiDraftResponse {
  private final String id;
  private final String status;
  private final String updatedAt;

  @Builder
  private ApproveMemeEmojiDraftResponse(String id, String status, String updatedAt){
    this.id = id;
    this.status = status;
    this.updatedAt = updatedAt;
  }

  public static ApproveMemeEmojiDraftResponse from(MemeEmojiPack memeEmojiPack){
    return ApproveMemeEmojiDraftResponse.builder()
        .id(memeEmojiPack.getId())
        .status(memeEmojiPack.getStatus().getCode())
        .updatedAt(UseCaseSupport.isoInstant(memeEmojiPack.getUpdatedAt()))
        .build();
  }

  public static ApproveMemeEmojiDraftResponse from(ApproveMemeEmojiTxnResult result){
    return ApproveMemeEmojiDraftResponse.builder()
        .id(result.getId())
        .status(result.getStatus().getCode())
        .updatedAt(UseCaseSupport.isoInstant(result.getUpdatedAt()))
        .build();
  }
}
