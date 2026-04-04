package com.memecommerce.meme.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteMemeCommand {

  private final String id;
  private final boolean flags;

  @Builder
  private DeleteMemeCommand(String id, boolean flags){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.flags = flags;
  }

  public static DeleteMemeCommand of(String id, boolean flags){
    return DeleteMemeCommand.builder()
        .id(id)
        .flags(flags)
        .build();
  }
}
