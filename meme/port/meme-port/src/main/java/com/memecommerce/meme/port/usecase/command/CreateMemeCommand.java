package com.memecommerce.meme.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateMemeCommand {

  private static final int MAX_IMAGE_COUNT = 10;

  private final String sub;
  private final String name;
  private final String description;

  @Builder
  private CreateMemeCommand(String sub, String name, String description) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.name = ValidationAssert.requireNonBlank("name",name);
    this.description = ValidationAssert.requireNonBlank("description",description);
  }

  public static CreateMemeCommand of(
      String sub, String name, String description) {
    return CreateMemeCommand.builder()
        .sub(sub)
        .name(name)
        .description(description)
        .build();
  }
}