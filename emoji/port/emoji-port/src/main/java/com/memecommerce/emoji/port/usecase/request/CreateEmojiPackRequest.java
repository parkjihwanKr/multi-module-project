package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateEmojiPackRequest {

  private final String sub;
  private final String name;
  private final String description;
  private final boolean isDerivative;
  private final List<CreateEmojiImageRequest> emojiImageRequests;

  @Builder
  private CreateEmojiPackRequest(
      String sub, String name, String description,
      boolean isDerivative, List<CreateEmojiImageRequest> emojiImageRequests){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
    if (emojiImageRequests == null || emojiImageRequests.isEmpty())
      throw new EmojiCustomException(EmojiExceptionCode.REQUIRED_IMAGE_FILE);
    this.isDerivative = isDerivative;
    this.emojiImageRequests = emojiImageRequests;
  }

  public static CreateEmojiPackRequest of(
      String sub, String name, String description,
      boolean isDerivative, List<CreateEmojiImageRequest> emojiImageRequests){
    return CreateEmojiPackRequest.builder()
        .sub(sub)
        .name(name)
        .description(description)
        .isDerivative(isDerivative)
        .emojiImageRequests(emojiImageRequests)
        .build();
  }
}
