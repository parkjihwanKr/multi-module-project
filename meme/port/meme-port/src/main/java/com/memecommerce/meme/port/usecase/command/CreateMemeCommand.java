package com.memecommerce.meme.port.usecase.command;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateMemeCommand {

  private static final int MAX_IMAGE_COUNT = 10;

  private final String name;
  private final String description;
  private final String ownerNickname;
  private final boolean allowDerivative;
  private final boolean allowCommercialUse;

  @Builder
  private CreateMemeCommand(
      String name, String description,
      String ownerNickname, boolean allowDerivative, boolean allowCommercialUse) {
    ContentTextAssert.requireTitle("이름", name);
    this.name = ValidationAssert.requireNonBlank("name",name);
    ContentTextAssert.requireDescription("설명", description);
    this.description = ValidationAssert.requireNonBlank("description",description);
    this.ownerNickname = ValidationAssert.requireNonBlank("ownerNickname", ownerNickname);
    this.allowDerivative = allowDerivative;
    this.allowCommercialUse = allowCommercialUse;
  }

  public static CreateMemeCommand of(
      String name, String description,
      String ownerNickname, boolean allowDerivative, boolean allowCommercialUse) {
    return CreateMemeCommand.builder()
        .name(name)
        .description(description)
        .ownerNickname(ownerNickname)
        .allowCommercialUse(allowCommercialUse)
        .allowDerivative(allowDerivative)
        .build();
  }
}