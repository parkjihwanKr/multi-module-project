package com.memecommerce.meme.domain.entity;

import java.time.Instant;

public class MemeFactory {

  public Meme of(String name, String description, String sub, Instant now){
    return Meme.Builder.builder()
        .name(name)
        .description(description)
        .createdAt(now)
        .updatedAt(now)
        .status(MemeStatus.REGISTERED)
        .highlight(false)
        .ownerSub(sub)
        .build();
  }
}
