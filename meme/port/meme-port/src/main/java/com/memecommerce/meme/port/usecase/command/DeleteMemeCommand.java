package com.memecommerce.meme.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteMemeCommand {

  private final String id;
  private final Long ver;
  private final boolean flags;

  @Builder
  private DeleteMemeCommand(String id, Long ver, boolean flags){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.ver = ValidationAssert.requireNonNull("ver", ver);
    this.flags = flags;
  }

  public static DeleteMemeCommand of(String id, Long ver, boolean flags){
    return DeleteMemeCommand.builder()
        .id(id)
        .ver(ver)
        .flags(flags)
        .build();
  }
}
