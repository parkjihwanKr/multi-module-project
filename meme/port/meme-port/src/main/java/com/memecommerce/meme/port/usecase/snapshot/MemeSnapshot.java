package com.memecommerce.meme.port.usecase.snapshot;

import com.memecommerce.meme.domain.entity.Meme;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MemeSnapshot {
  private final String id;
  private final String name;
  private final String description;
  private final String status;
  private final Boolean allowDerivative;
  private final Boolean allowCommercialUse;
  private final Boolean isDeleted;

  public static MemeSnapshot from(Meme meme){
    return MemeSnapshot.builder()
        .id(meme.getId())
        .name(meme.getName())
        .description(meme.getDescription())
        .status(meme.getStatus() == null ? null : meme.getStatus().getCode())
        .allowDerivative(meme.getAllowDerivative())
        .allowCommercialUse(meme.getAllowCommercialUse())
        .isDeleted(meme.getIsDeleted())
        .build();
  }
}
