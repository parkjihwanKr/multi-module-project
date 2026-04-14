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

  public static MemeSnapshot from(Meme meme){
    return MemeSnapshot.builder()
        .id(meme.getId())
        .name(meme.getName())
        .description(meme.getDescription())
        .build();
  }
}
