package com.memecommerce.memeemoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.port.usecase.support.MemeEmojiAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class FinalMemeEmojiImageDecisionRequest {
  private final String imageId;
  private final boolean approve;
  private final String rejectReason;

  @Builder
  private FinalMemeEmojiImageDecisionRequest(String imageId, Boolean approve, String rejectReason) {
    this.imageId = ValidationAssert.requireNonBlank("imageId", imageId);
    this.approve = ValidationAssert.requireNonNull("approve", approve);
    this.rejectReason = ValidationAssert.trimToNull(rejectReason);
    MemeEmojiAssert.requireRejectReasonWhenRejected(this.approve, this.rejectReason);
  }

  public static FinalMemeEmojiImageDecisionRequest of(
      String imageId, Boolean approve, String rejectReason) {
    return FinalMemeEmojiImageDecisionRequest.builder()
        .imageId(imageId)
        .approve(approve)
        .rejectReason(rejectReason)
        .build();
  }
}
