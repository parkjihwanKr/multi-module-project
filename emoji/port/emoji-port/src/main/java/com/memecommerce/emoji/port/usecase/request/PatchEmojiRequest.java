package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.utils.UseCaseSupport;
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
      List<PatchEmojiImageRequest> emojiImageRequests) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.emojiId = ValidationAssert.requireNonBlank("id", emojiId);
    this.name = UseCaseSupport.trimToNull(name);
    this.description = ValidationAssert.trimToNull(description);
    this.emojiImageRequests = emojiImageRequests == null ? List.of() : List.copyOf(emojiImageRequests);

    if (this.name == null && this.description == null && this.emojiImageRequests.isEmpty()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "이모지 이름, 설명, 이미지 중 하나 이상은 수정 요청에 포함되어야합니다.");
    }
  }

  public static PatchEmojiRequest of(
      String sub, String emojiId, String name, String description,
      List<PatchEmojiImageRequest> emojiImageRequests) {
    return PatchEmojiRequest.builder()
        .sub(sub)
        .emojiId(emojiId)
        .name(name)
        .description(description)
        .emojiImageRequests(emojiImageRequests)
        .build();
  }

  public boolean hasImageChanges() {
    return !emojiImageRequests.isEmpty();
  }
}