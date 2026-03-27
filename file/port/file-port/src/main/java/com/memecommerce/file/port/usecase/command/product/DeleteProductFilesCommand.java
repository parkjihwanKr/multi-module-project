package com.memecommerce.file.port.usecase.command.product;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class DeleteProductFilesCommand {

  private final String sub;
  private final List<String> pkList;
  private final List<String> skList;

  @Builder
  private DeleteProductFilesCommand(
      String sub, List<String> pkList, List<String> skList) {

    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonNull("pkList", pkList);
    ValidationAssert.requireNonNull("skList", skList);

    this.sub = sub;
    this.pkList = List.copyOf(pkList);
    this.skList = List.copyOf(skList);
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