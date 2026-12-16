package com.memecommerce.file.port.event.usecase.command;

import java.util.List;

public record CreateMemeEmojiFileEventCommand(
    String userSub, String memeEmojiId, List<Item> fileRequests) {
  public CreateMemeEmojiFileEventCommand {
    fileRequests = fileRequests == null ? List.of() : List.copyOf(fileRequests);
  }

  public record Item(
      long size, String mimeType, String fileKey, String originalFilename, boolean primary) {}
}
