package com.memecommerce.meme.port.usecase.request;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateMemeRequest {

  private static final int MAX_IMAGE_COUNT = 10;

  private final String sub;
  private final String name;
  private final String description;
  private final boolean allowDerivative;
  private final boolean allowCommercialUse;

  @Builder
  private CreateMemeRequest(
      String sub, String name, String description,
      boolean allowDerivative, boolean allowCommercialUse) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    ContentTextAssert.requireTitle("이름", name);
    this.name = ValidationAssert.requireNonBlank("name",name);
    ContentTextAssert.requireDescription("설명", description);
    this.description = ValidationAssert.requireNonBlank("description",description);
    this.allowDerivative = allowDerivative;
    this.allowCommercialUse = allowCommercialUse;
  }

  public static CreateMemeRequest of(
      String sub, String name, String description,
      boolean allowDerivative, boolean allowCommercialUse) {
    return CreateMemeRequest.builder()
        .sub(sub)
        .name(name)
        .description(description)
        .allowDerivative(allowDerivative)
        .allowCommercialUse(allowCommercialUse)
        .build();
  }
}