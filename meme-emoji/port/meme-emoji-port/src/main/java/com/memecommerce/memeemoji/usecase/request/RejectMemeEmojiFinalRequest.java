package com.memecommerce.memeemoji.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiReason;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiFinalRequest {
  private final String sub;
  private final String id;
  private final MemeEmojiReason reason;

  @Builder
  private RejectMemeEmojiFinalRequest(String sub, String id, MemeEmojiReason reason) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.reason = ValidationAssert.requireNonNull("reason", reason);
  }

  public static RejectMemeEmojiFinalRequest of(String sub, String id, MemeEmojiReason reason) {
    return RejectMemeEmojiFinalRequest.builder()
        .sub(sub)
        .id(id)
        .reason(reason)
        .build();
  }
}
