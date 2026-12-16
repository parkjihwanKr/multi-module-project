package com.memecommerce.meme.port.usecase.command;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeCommand {
  private final String id;
  private final Long ver;
  private final String name;
  private final String description;

  @Builder
  private PatchMemeCommand(
      String id, Long ver, String name, String description){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.ver = ValidationAssert.requireNonNull("ver", ver);
    ContentTextAssert.requireTitle("이름", name);
    this.name = ValidationAssert.requireNonBlank("name", name);
    ContentTextAssert.requireDescription("설명", description);
    this.description
        = ValidationAssert.requireNonBlank("description", description);
  }

  public static PatchMemeCommand of(
      String id, Long ver, String name, String description){
    return PatchMemeCommand.builder()
        .id(id)
        .ver(ver)
        .name(name)
        .description(description)
        .build();
  }
}
