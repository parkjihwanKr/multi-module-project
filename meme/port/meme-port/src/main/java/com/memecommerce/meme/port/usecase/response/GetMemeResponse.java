package com.memecommerce.meme.port.usecase.response;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.entity.MemeStatus;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMemeResponse {
  private final String name;
  private final String description;
  private final boolean highlight;
  private final String status;

  private final Boolean allowDerivative;
  private final Boolean allowCommercialUse;

  private final String createdAt;

  @Builder
  private GetMemeResponse(
      String name, String description, boolean highlight, MemeStatus status,
      Boolean allowDerivative, Boolean allowCommercialUse, Instant createdAt){
    this.name = name;
    this.description = description;
    this.highlight = highlight;
    this.status = status.getCode();
    this.allowDerivative = allowDerivative;
    this.allowCommercialUse = allowCommercialUse;
    this.createdAt = toIsoInstantString(createdAt);
  }

  public static GetMemeResponse from(Meme meme){
    return GetMemeResponse.builder()
        .name(meme.getName())
        .description(meme.getDescription())
        .highlight(meme.getHighlight())
        .status(meme.getStatus())
        .allowDerivative(meme.getAllowDerivative())
        .allowCommercialUse(meme.getAllowCommercialUse())
        .createdAt(meme.getCreatedAt())
        .build();
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}
