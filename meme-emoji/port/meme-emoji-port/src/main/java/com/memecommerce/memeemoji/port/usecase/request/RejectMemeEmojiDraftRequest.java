package com.memecommerce.memeemoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiDraftRequest {

  private final String sub;
  private final String id;
  private final String reason;
  @Builder
  private RejectMemeEmojiDraftRequest(String sub, String id, String reason){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.reason = ValidationAssert.requireNonBlank("reason", reason);
  }

  public static RejectMemeEmojiDraftRequest of(String sub, String id, String reason){
    return RejectMemeEmojiDraftRequest.builder()
        .sub(sub)
        .id(id)
        .reason(reason)
        .build();
  }
}
