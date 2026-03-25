package com.memecommerce.meme.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateMemeRequest {

  private static final int MAX_IMAGE_COUNT = 10;

  private final String sub;
  private final String name;
  private final String description;

  @Builder
  private CreateMemeRequest(String sub, String name, String description) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.name = ValidationAssert.requireNonBlank("name",name);
    this.description = ValidationAssert.requireNonBlank("description",description);
  }

  public static CreateMemeRequest of(
      String sub, String name, String description) {
    return CreateMemeRequest.builder()
        .sub(sub)
        .name(name)
        .description(description)
        .build();
  }
}