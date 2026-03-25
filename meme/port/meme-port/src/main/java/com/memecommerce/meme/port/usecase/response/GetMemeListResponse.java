package com.memecommerce.meme.port.usecase.response;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.entity.MemeStatus;
import java.time.Instant;
import lombok.Getter;

@Getter
public final class GetMemeListResponse {
  private final String id;
  private final String ownerSub;
  private final String name;
  private final String description;
  private final boolean highlight;
  private final MemeStatus status;
  private final Instant createdAt;
  private final Instant updatedAt;

  private GetMemeListResponse(
      String id,
      String ownerSub,
      String name,
      String description,
      boolean highlight,
      MemeStatus status,
      Instant createdAt,
      Instant updatedAt) {
    this.id = id;
    this.ownerSub = ownerSub;
    this.name = name;
    this.description = description;
    this.highlight = highlight;
    this.status = status;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static GetMemeListResponse from(Meme meme) {
    return new GetMemeListResponse(
        meme.getId(),
        meme.getOwnerSub(),
        meme.getName(),
        meme.getDescription(),
        meme.getHighlight(),
        meme.getStatus(),
        meme.getCreatedAt(),
        meme.getUpdatedAt());
  }
}