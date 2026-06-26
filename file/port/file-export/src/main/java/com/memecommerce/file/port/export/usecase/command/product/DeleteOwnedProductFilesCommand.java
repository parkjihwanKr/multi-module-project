package com.memecommerce.file.port.export.usecase.command.product;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class DeleteOwnedProductFilesCommand {

  private final String sub;
  private final List<String> keyList;

  @Builder
  public DeleteOwnedProductFilesCommand(String sub, List<String> keyList) {
    this.sub = sub;
    this.keyList = keyList;
  }

  public static DeleteOwnedProductFilesCommand of(
      String sub, List<String> keyList) {
    return DeleteOwnedProductFilesCommand.builder()
        .sub(sub)
        .keyList(keyList)
        .build();
  }
}