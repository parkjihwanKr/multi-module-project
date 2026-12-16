package com.memecommerce.emoji.app.support;

import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.port.export.usecase.command.emoji.DeleteEmojiFileCommand;
import java.util.List;
import org.slf4j.Logger;

public final class EmojiFileCleanupSupport {
  private EmojiFileCleanupSupport() {}

  public static void cleanupQuietly(
      FileOutboundPortV1 fileOutboundPort,
      String userSub,
      List<String> fileKeys,
      Logger log) {
    if (fileKeys == null || fileKeys.isEmpty()) return;

    try {
      fileOutboundPort.deleteEmojiImageFiles(DeleteEmojiFileCommand.of(userSub, fileKeys));
    } catch (Exception e) {
      log.warn("deleteEmojiImageFiles failed", e);
    }
  }
}
