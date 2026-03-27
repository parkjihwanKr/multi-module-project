package com.memecommerce.file.port.usecase.command.product;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class DeleteOwnedProductFilesCommand {

  private final String sub;
  private final List<String> keyList;

  @Builder
  private DeleteOwnedProductFilesCommand(
      String sub, List<String> keyList) {

    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonNull("keyList", keyList);

    this.sub = sub;
    this.keyList = List.copyOf(keyList);
  }

  public static DeleteOwnedProductFilesCommand of(
      String sub, List<String> keyList) {
    return DeleteOwnedProductFilesCommand.builder()
        .sub(sub)
        .keyList(keyList)
        .build();
  }
}