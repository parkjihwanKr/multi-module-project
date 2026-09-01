package com.memecommerce.file.port.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateFileCommand {

  @Builder
  public CreateFileCommand() {

  }

  public static CreateFileCommand of(){
    return CreateFileCommand.builder().build();
  }
}
