package com.memecommerce.memeemoji.port.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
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
  private final MemeEmojiPackStatus status;
  private final String updatedAt;

  @Builder
  private PatchMemeEmojiResponse(
      String id,
      String name,
      String description,
      String details,
      MemeEmojiPackStatus status,
      Instant updatedAt) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.details = details;
    this.status = status;
    this.updatedAt = toIsoInstantString(updatedAt);
  }

  public static PatchMemeEmojiResponse from(MemeEmojiPack memeEmojiPack) {
    return PatchMemeEmojiResponse.builder()
        .id(memeEmojiPack.getId())
        .name(memeEmojiPack.getName())
        .description(memeEmojiPack.getDescription())
        .details(memeEmojiPack.getDetails())
        .status(memeEmojiPack.getStatus())
        .updatedAt(memeEmojiPack.getUpdatedAt())
        .build();
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}
