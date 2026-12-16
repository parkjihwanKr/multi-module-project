package com.memecommerce.memeemoji.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiDraftRequest {

  private final String sub;
  private final String id;
  private final String reason;
  private final String rejectReasonDetails;

  @Builder
  private RejectMemeEmojiDraftRequest(String sub, String id, String reason, String rejectReasonDetails){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.reason = ValidationAssert.requireNonBlank("reason", reason);
    this.rejectReasonDetails
        = ValidationAssert.requireNonNull("rejectReasonDetails", rejectReasonDetails);
  }

  public static RejectMemeEmojiDraftRequest of(
      String sub, String id, String reason, String rejectReasonDetails){
    return RejectMemeEmojiDraftRequest.builder()
        .sub(sub)
        .id(id)
        .reason(reason)
        .rejectReasonDetails(rejectReasonDetails)
        .build();
  }
}
