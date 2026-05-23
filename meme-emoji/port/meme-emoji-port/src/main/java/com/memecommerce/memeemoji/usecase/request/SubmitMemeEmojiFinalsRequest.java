package com.memecommerce.memeemoji.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.usecase.request.image.ImageOneRequest;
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
    ValidationAssert.requireNonNull("imageRequests", imageRequests);
    if (imageRequests.size() > 10)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.IMAGE_MAX_SIZE);
    if (imageRequests.isEmpty()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_IMAGE_FILE);
    }
    long primaryImageCount = imageRequests.stream()
        .filter(ImageOneRequest::isPrimary)
        .count();
    if (primaryImageCount != 1) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.PRIMARY_IMAGE_MUST_BE_ONE);
    }
    this.imageRequests = List.copyOf(imageRequests);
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
