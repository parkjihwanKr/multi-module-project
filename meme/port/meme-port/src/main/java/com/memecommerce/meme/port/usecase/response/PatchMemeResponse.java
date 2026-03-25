package com.memecommerce.meme.port.usecase.response;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.entity.MemeStatus;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeResponse {
  private final String id;
  private final String ownerSub;
  private final String name;
  private final String description;
  private final boolean highlight;
  private final MemeStatus status;
  private final Instant createdAt;
  private final Instant updatedAt;

  @Builder
  private PatchMemeResponse(
      String id, String ownerSub, String name,
      String description, boolean highlight, MemeStatus status,
      Instant createdAt, Instant updatedAt) {
    this.id = id;
    this.ownerSub = ownerSub;
    this.name = name;
    this.description = description;
    this.highlight = highlight;
    this.status = status;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static PatchMemeResponse from(Meme meme) {
    return PatchMemeResponse.builder()
        .id(meme.getId())
        .ownerSub(meme.getOwnerSub())
        .name(meme.getName())
        .description(meme.getDescription())
        .highlight(meme.getHighlight())
        .status(meme.getStatus())
        .createdAt(meme.getCreatedAt())
        .updatedAt(meme.getUpdatedAt())
        .build();
  }
}