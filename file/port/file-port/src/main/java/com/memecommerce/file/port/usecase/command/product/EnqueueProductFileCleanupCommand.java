package com.memecommerce.file.port.usecase.command.product;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class EnqueueProductFileCleanupCommand {
  private final String userSub;
  private final List<String> pkList;
  private final List<String> skList;

  @Builder
  private EnqueueProductFileCleanupCommand(
      String userSub, List<String> pkList, List<String> skList){
    this.userSub = ValidationAssert.requireNonNull("userSub", userSub);
    this.pkList = pkList;
    this.skList = skList;
  }

  public boolean isEmpty() {
    return pkList == null || skList == null || pkList.isEmpty() || skList.isEmpty();
  }

  public static EnqueueProductFileCleanupCommand of(String userSub){
    return EnqueueProductFileCleanupCommand.builder()
        .userSub(userSub)
        .pkList(Collections.emptyList())
        .skList(Collections.emptyList())
        .build();
  }

  public static EnqueueProductFileCleanupCommand of(
      String userSub, List<String> pkList, List<String> skList){
    return EnqueueProductFileCleanupCommand.builder()
        .userSub(userSub)
        .pkList(pkList)
        .skList(skList)
        .build();
  }
}

