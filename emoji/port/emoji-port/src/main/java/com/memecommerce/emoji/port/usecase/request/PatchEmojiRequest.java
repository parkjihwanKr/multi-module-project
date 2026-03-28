package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchEmojiRequest {

  private final String sub;
  private final String emojiId;
  private final String name;
  private final String description;
  private final List<PatchEmojiImageRequest> emojiImageRequests;

  @Builder
  private PatchEmojiRequest(
      String sub, String emojiId, String name, String description,
      List<PatchEmojiImageRequest> emojiImageRequests){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.emojiId = ValidationAssert.requireNonBlank("id", emojiId);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
    if (emojiImageRequests.isEmpty())
      throw new EmojiCustomException(EmojiExceptionCode.REQUIRED_IMAGE_FILE);
    this.emojiImageRequests = emojiImageRequests;
  }

  public static PatchEmojiRequest of(
      String sub, String emojiId, String name, String description,
      List<PatchEmojiImageRequest> emojiImageRequests){
    return PatchEmojiRequest.builder()
        .sub(sub)
        .emojiId(emojiId)
        .name(name)
        .description(description)
        .emojiImageRequests(emojiImageRequests)
        .build();
  }
}
