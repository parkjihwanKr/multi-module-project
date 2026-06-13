package com.memecommerce.file.port.usecase.command.emoji;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class EmojiFileCleanupCommand {

  private final String userSub;
  private final List<String> pkList;
  private final List<String> skList;
  private final List<FileSnapshot> fileSnapshots;

  @Builder
  private EmojiFileCleanupCommand(
      String userSub,
      List<String> pkList,
      List<String> skList,
      List<FileSnapshot> fileSnapshots
  ) {
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.pkList = pkList == null ? List.of() : List.copyOf(pkList);
    this.skList = skList == null ? List.of() : List.copyOf(skList);
    this.fileSnapshots = fileSnapshots == null ? List.of() : List.copyOf(fileSnapshots);
  }

  public boolean isEmpty() {
    return pkList.isEmpty() || skList.isEmpty();
  }

  public static EmojiFileCleanupCommand empty(String userSub) {
    return EmojiFileCleanupCommand.builder()
        .userSub(userSub)
        .pkList(Collections.emptyList())
        .skList(Collections.emptyList())
        .fileSnapshots(Collections.emptyList())
        .build();
  }

  public static EmojiFileCleanupCommand of(
      String userSub,
      List<String> pkList,
      List<String> skList,
      List<FileSnapshot> fileSnapshots
  ) {
    return EmojiFileCleanupCommand.builder()
        .userSub(userSub)
        .pkList(pkList)
        .skList(skList)
        .fileSnapshots(fileSnapshots)
        .build();
  }
}
