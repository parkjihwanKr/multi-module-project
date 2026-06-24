package com.memecommerce.meme.domain.factory;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.entity.MemeStatus;
import java.time.Instant;

public class MemeFactory {

  public Meme of(String name, String description, String sub, Instant now) {
    return Meme.builder()
        .name(name)
        .description(description)
        .createdAt(now)
        .updatedAt(now)
        .status(MemeStatus.REGISTERED)
        .highlight(false)
        .build();
  }
}