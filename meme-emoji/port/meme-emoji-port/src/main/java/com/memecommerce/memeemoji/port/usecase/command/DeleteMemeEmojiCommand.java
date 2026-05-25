package com.memecommerce.memeemoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteMemeEmojiCommand {

  private final String id;
  private final boolean flag;

  @Builder
  private DeleteMemeEmojiCommand(String id, boolean flag){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.flag = flag;
  }

  public static DeleteMemeEmojiCommand of(String id, boolean flag){
    return DeleteMemeEmojiCommand.builder()
        .id(id)
        .flag(flag)
        .build();
  }
}
