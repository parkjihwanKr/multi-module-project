package com.memecommerce.file.port.usecase.query;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeImageQuery {

  private final String name;

  @Builder
  private CreateMemeImageQuery(String name){
    this.name = name;
  }

  public static CreateMemeImageQuery of(String name){
    return CreateMemeImageQuery.builder().name(name).build();
  }
}
