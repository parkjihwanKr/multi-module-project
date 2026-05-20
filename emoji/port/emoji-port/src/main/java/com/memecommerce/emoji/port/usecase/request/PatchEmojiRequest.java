package com.memecommerce.emoji.port.usecase.request;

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
    this.sub = requireNonBlank("sub", sub);
    this.emojiId = requireNonBlank("id", emojiId);
    this.name = trimToNull(name);
    this.description = trimToNull(description);
    this.emojiImageRequests = emojiImageRequests == null ? List.of() : List.copyOf(emojiImageRequests);

    if (this.name == null && this.description == null && this.emojiImageRequests.isEmpty()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "name, description, or images is required");
    }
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

  public boolean hasImageChanges() {
    return !emojiImageRequests.isEmpty();
  }

  private static String requireNonBlank(String fieldName, String value) {
    String normalized = trimToNull(value);
    if (normalized == null) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, fieldName);
    }
    return normalized;
  }

  private static String trimToNull(String value) {
    if (value == null) return null;

    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }
}
