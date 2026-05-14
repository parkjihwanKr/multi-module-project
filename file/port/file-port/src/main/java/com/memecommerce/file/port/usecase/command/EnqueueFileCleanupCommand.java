package com.memecommerce.file.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class EnqueueFileCleanupCommand {
  private final String userSub;
  private final List<String> pkList;
  private final List<String> skList;

  @Builder
  private EnqueueFileCleanupCommand(
      String userSub, List<String> pkList, List<String> skList) {
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.pkList = pkList == null ? List.of() : List.copyOf(pkList);
    this.skList = skList == null ? List.of() : List.copyOf(skList);
  }

  public boolean isEmpty() {
    return pkList.isEmpty() || skList.isEmpty();
  }

  public static EnqueueFileCleanupCommand empty(String userSub) {
    return EnqueueFileCleanupCommand.builder()
        .userSub(userSub)
        .pkList(Collections.emptyList())
        .skList(Collections.emptyList())
        .build();
  }

  public static EnqueueFileCleanupCommand of(
      String userSub, List<String> pkList, List<String> skList) {
    return EnqueueFileCleanupCommand.builder()
        .userSub(userSub)
        .pkList(pkList)
        .skList(skList)
        .build();
  }
}
