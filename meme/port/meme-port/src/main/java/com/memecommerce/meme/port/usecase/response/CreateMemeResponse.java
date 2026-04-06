package com.memecommerce.meme.port.usecase.response;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.meme.domain.entity.Meme;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeResponse {
  private final String name;
  private final String description;
  private final String createdAt;
  private final String updatedAt;

  @Builder
  private CreateMemeResponse(
      String name, String description, Instant createdAt, Instant updatedAt){
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
    this.createdAt = toIsoInstantString(createdAt);
    this.updatedAt = toIsoInstantString(updatedAt);
  }

  public static CreateMemeResponse from(Meme meme){
    return CreateMemeResponse.builder()
        .name(meme.getName())
        .description(meme.getDescription())
        .createdAt(meme.getCreatedAt())
        .updatedAt(meme.getUpdatedAt())
        .build();
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}
