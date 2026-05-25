package com.memecommerce.memeemoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.port.usecase.request.image.ImageOneRequest;
import com.memecommerce.memeemoji.port.usecase.support.MemeEmojiAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeEmojiRequest {

  private final String sub;
  private final String id;
  private final String name;
  private final String description;
  private final String details;
  private final List<ImageOneRequest> imageRequests;

  @Builder
  private PatchMemeEmojiRequest(
      String sub,
      String id,
      String name,
      String description,
      String details,
      List<ImageOneRequest> imageRequests) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
    this.details = ValidationAssert.trimToNull(details);
    this.imageRequests = MemeEmojiAssert.requireImageRequests(imageRequests);
  }

  public static PatchMemeEmojiRequest of(
      String sub,
      String id,
      String name,
      String description,
      String details,
      List<ImageOneRequest> imageRequests) {
    return PatchMemeEmojiRequest.builder()
        .sub(sub)
        .id(id)
        .name(name)
        .description(description)
        .details(details)
        .imageRequests(imageRequests)
        .build();
  }
}
