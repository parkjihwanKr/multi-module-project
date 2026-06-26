package com.memecommerce.file.port.export.usecase.command.product;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class DeleteProductFilesCommand {

  private final String sub;
  private final List<String> pkList;
  private final List<String> skList;

  @Builder
  private DeleteProductFilesCommand(String sub, List<String> pkList, List<String> skList) {
    this.sub = sub;
    this.pkList = pkList;
    this.skList = skList;
  }

  public static DeleteProductFilesCommand of(
      String sub, List<String> pkList, List<String> skList) {
    return DeleteProductFilesCommand.builder()
        .sub(sub)
        .pkList(pkList)
        .skList(skList)
        .build();
  }
}