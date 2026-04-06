package com.memecommerce.meme.port.usecase.response;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.entity.MemeStatus;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Getter;

@Getter
public final class GetMemeListResponse {
  private final String id;
  private final String name;
  private final String description;
  private final boolean highlight;
  private final String status;
  private final String createdAt;
  private final String updatedAt;

  private GetMemeListResponse(
      String id,
      String name,
      String description,
      boolean highlight,
      MemeStatus status,
      Instant createdAt,
      Instant updatedAt) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.highlight = highlight;
    this.status = status.getCode();
    this.createdAt = toIsoInstantString(createdAt);
    this.updatedAt = toIsoInstantString(updatedAt);
  }

  public static GetMemeListResponse from(Meme meme) {
    return new GetMemeListResponse(
        meme.getId(),
        meme.getName(),
        meme.getDescription(),
        meme.getHighlight(),
        meme.getStatus(),
        meme.getCreatedAt(),
        meme.getUpdatedAt());
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}