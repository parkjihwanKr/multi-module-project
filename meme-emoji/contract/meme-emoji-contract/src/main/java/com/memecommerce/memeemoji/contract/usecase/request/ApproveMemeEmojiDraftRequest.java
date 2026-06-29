package com.memecommerce.memeemoji.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiDraftRequest {

  private final String sub;
  private final String id;

  @Builder
  private ApproveMemeEmojiDraftRequest(String sub, String id){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
  }

  public static ApproveMemeEmojiDraftRequest of(String sub, String id){
    return ApproveMemeEmojiDraftRequest.builder()
        .sub(sub)
        .id(id)
        .build();
  }
}
