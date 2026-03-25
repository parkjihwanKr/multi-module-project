package com.memecommerce.meme.port.usecase.response;

import com.memecommerce.meme.domain.entity.Meme;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreateMemeResponse {
  private final String name;
  private final String description;
  private final Long createdAt;
  private final Long updatedAt;

  public static CreateMemeResponse from(Meme meme){
    return CreateMemeResponse.builder()
        .name(meme.getName())
        .description(meme.getDescription())
        .createdAt(meme.getCreatedAt().toEpochMilli())
        .updatedAt(meme.getUpdatedAt().toEpochMilli())
        .build();
  }
}
