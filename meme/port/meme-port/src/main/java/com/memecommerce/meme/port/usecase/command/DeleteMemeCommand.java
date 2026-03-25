package com.memecommerce.meme.port.usecase.command;

import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteMemeCommand {

  private final String id;
  private final Instant now;
  private final boolean flags;

  @Builder
  private DeleteMemeCommand(String id, Instant now, boolean flags){
    this.id = id;
    this.now = now;
    this.flags = flags;
  }

  public static DeleteMemeCommand of(String id, Instant now, boolean flags){
    return DeleteMemeCommand.builder()
        .id(id)
        .now(now)
        .flags(flags)
        .build();
  }
}
