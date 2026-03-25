package com.memecommerce.meme.port.usecase.response;

import com.memecommerce.meme.domain.entity.Meme;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteMemeResponse {

  private final String name;
  private final boolean isDeleted;
  private final String deletedAt;

  @Builder
  private SoftDeleteMemeResponse(
      String name, boolean isDeleted, String deletedAt){
    this.name = name;
    this.isDeleted = isDeleted;
    this.deletedAt = deletedAt;
  }

  public static SoftDeleteMemeResponse from(Meme meme){
    return SoftDeleteMemeResponse.builder().build();
  }
}
