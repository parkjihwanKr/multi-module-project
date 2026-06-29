package com.memecommerce.memeemoji.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiDraftRequest {

  private final String sub;
  private final String id;
  private final String reason;
  private final String cancelReasonDetails;

  @Builder
  private RejectMemeEmojiDraftRequest(String sub, String id, String reason, String cancelReasonDetails){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.reason = ValidationAssert.requireNonBlank("reason", reason);
    this.cancelReasonDetails
        = ValidationAssert.requireNonNull("cancelReasonDetails", cancelReasonDetails);
  }

  public static RejectMemeEmojiDraftRequest of(
      String sub, String id, String reason, String cancelReasonDetails){
    return RejectMemeEmojiDraftRequest.builder()
        .sub(sub)
        .id(id)
        .reason(reason)
        .cancelReasonDetails(cancelReasonDetails)
        .build();
  }
}
