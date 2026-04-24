package com.memecommerce.order.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteRestoreCommand {

  private final String id;
  private final boolean flag;
  private final Long expectedVer;

  @Builder
  DeleteRestoreCommand(String id, boolean flag, Long expectedVer){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.flag = flag;
    this.expectedVer = ValidationAssert.requireNonNull("expectedVer", expectedVer);
  }

  public static DeleteRestoreCommand of(String id, boolean flag, Long expectedVer){
    return DeleteRestoreCommand.builder()
        .id(id)
        .flag(flag)
        .expectedVer(expectedVer)
        .build();
  }
}
