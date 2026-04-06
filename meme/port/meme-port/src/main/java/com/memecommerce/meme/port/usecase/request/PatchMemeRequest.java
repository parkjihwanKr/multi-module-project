package com.memecommerce.meme.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeRequest {

  // memeId
  private final String id;
  private final String sub;
  private final String name;
  private final String description;

  @Builder
  private PatchMemeRequest(
      String id, String sub, String name, String description){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
  }

  public static PatchMemeRequest of(
      String id, String sub, String name, String description){
    return PatchMemeRequest.builder()
        .id(id)
        .sub(sub)
        .name(name)
        .description(description)
        .build();
  }
}
