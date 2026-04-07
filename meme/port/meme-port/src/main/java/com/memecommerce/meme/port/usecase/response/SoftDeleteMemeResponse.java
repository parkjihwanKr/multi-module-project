package com.memecommerce.meme.port.usecase.response;

import com.memecommerce.meme.domain.entity.Meme;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteMemeResponse {

  private final String name;
  private final boolean isDeleted;
  private final String deletedAt;

  @Builder
  private SoftDeleteMemeResponse(
      String name, boolean isDeleted, Instant deletedAt){
    this.name = name;
    this.isDeleted = isDeleted;
    this.deletedAt = toIsoInstantString(deletedAt);
  }

  public static SoftDeleteMemeResponse from(Meme meme){
    return SoftDeleteMemeResponse.builder()
        .name(meme.getName())
        .isDeleted(meme.getIsDeleted())
        .deletedAt(meme.getDeletedAt())
        .build();
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}
