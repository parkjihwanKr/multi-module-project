package com.memecommerce.file.port.event.usecase.command;

import java.util.List;

public record CreateEmojiFileEventCommand(
    String userSub, String pubId, String nickname, List<Item> fileRequests) {
  public CreateEmojiFileEventCommand {
    fileRequests = fileRequests == null ? List.of() : List.copyOf(fileRequests);
  }

  public record Item(long size, String mimeType, String fileKey, String originalFilename) {}
}
