package com.memecommerce.memeemoji.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeEmojiResponse {

  private final String id;
  private final String name;
  private final String description;
  private final String details;
  private final MemeEmojiStatus status;
  private final String updatedAt;

  @Builder
  private PatchMemeEmojiResponse(
      String id,
      String name,
      String description,
      String details,
      MemeEmojiStatus status,
      Instant updatedAt) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.details = details;
    this.status = status;
    this.updatedAt = toIsoInstantString(updatedAt);
  }

  public static PatchMemeEmojiResponse from(MemeEmoji memeEmoji) {
    return PatchMemeEmojiResponse.builder()
        .id(memeEmoji.getId())
        .name(memeEmoji.getName())
        .description(memeEmoji.getDescription())
        .details(memeEmoji.getDetails())
        .status(memeEmoji.getStatus())
        .updatedAt(memeEmoji.getUpdatedAt())
        .build();
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}
