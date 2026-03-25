package com.memecommerce.meme.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeCommand {
  private final String id;
  private final String name;
  private final String description;
  private final Instant now;

  @Builder
  private PatchMemeCommand(
      String id, String name, String description, Instant now){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description
        = ValidationAssert.requireNonBlank("description", description);
    this.now = now;
  }

  public static PatchMemeCommand of(
      String id, String name, String description, Instant now){
    return PatchMemeCommand.builder()
        .id(id)
        .name(name)
        .description(description)
        .now(now).build();
  }
}
