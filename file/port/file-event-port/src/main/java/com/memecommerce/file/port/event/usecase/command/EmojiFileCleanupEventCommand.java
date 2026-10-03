package com.memecommerce.file.port.event.usecase.command;

import java.util.List;

public record EmojiFileCleanupEventCommand(
    String userSub, List<String> pkList, List<String> skList, List<Snapshot> fileSnapshots) {
  public EmojiFileCleanupEventCommand {
    pkList = pkList == null ? List.of() : List.copyOf(pkList);
    skList = skList == null ? List.of() : List.copyOf(skList);
    fileSnapshots = fileSnapshots == null ? List.of() : List.copyOf(fileSnapshots);
  }

  public boolean isEmpty() {
    return pkList.isEmpty() || skList.isEmpty();
  }

  public record Snapshot(String id, String key, String contentType, long size) {}
}
