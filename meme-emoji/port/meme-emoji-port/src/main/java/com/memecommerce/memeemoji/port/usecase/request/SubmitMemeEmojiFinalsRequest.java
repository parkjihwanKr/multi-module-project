package com.memecommerce.memeemoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.port.usecase.support.MemeEmojiAssert;
import com.memecommerce.memeemoji.port.usecase.request.image.ImageOneRequest;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SubmitMemeEmojiFinalsRequest {

  private final String sub;
  private final String id;
  private final List<ImageOneRequest> imageRequests;

  @Builder
  private SubmitMemeEmojiFinalsRequest(
      String sub, String id, List<ImageOneRequest> imageRequests) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.imageRequests = MemeEmojiAssert.requireFinalImageRequests(imageRequests);
  }

  public static SubmitMemeEmojiFinalsRequest of(
      String sub, String id, List<ImageOneRequest> imageRequests) {
    return SubmitMemeEmojiFinalsRequest.builder()
        .sub(sub)
        .id(id)
        .imageRequests(imageRequests)
        .build();
  }
}
