package com.memecommerce.memeemoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.port.usecase.support.MemeEmojiAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiFinalRequest {
  private final String sub;
  private final String id;
  private final List<FinalMemeEmojiImageDecisionRequest> imageDecisions;

  @Builder
  private ApproveMemeEmojiFinalRequest(
      String sub, String id, List<FinalMemeEmojiImageDecisionRequest> imageDecisions) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.imageDecisions = MemeEmojiAssert.requireFinalImageDecisions(imageDecisions);
  }

  public static ApproveMemeEmojiFinalRequest of(
      String sub, String id, List<FinalMemeEmojiImageDecisionRequest> imageDecisions) {
    return ApproveMemeEmojiFinalRequest.builder()
        .sub(sub)
        .id(id)
        .imageDecisions(imageDecisions)
        .build();
  }

}
