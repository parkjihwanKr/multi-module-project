package com.memecommerce.meme.port.usecase.request;

import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteMemeRequest {

  private final String id;
  private final String sub;
  private final boolean flags;

  @Builder
  private DeleteMemeRequest(String id, String sub, boolean flags){
    this.id = id;
    this.sub = sub;
    this.flags = flags;
  }

  public static DeleteMemeRequest of(String id, String sub, boolean flags){
    return DeleteMemeRequest.builder()
        .id(id)
        .sub(sub)
        .flags(flags)
        .build();
  }
}
