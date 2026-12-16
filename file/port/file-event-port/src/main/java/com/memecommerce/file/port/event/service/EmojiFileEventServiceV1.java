package com.memecommerce.file.port.event.service;

import com.memecommerce.file.port.event.usecase.command.CreateEmojiFileEventCommand;
import com.memecommerce.file.port.event.usecase.command.EmojiFileCleanupEventCommand;

public interface EmojiFileEventServiceV1 {
  EmojiFileCleanupEventCommand createWithCleanupHandle(CreateEmojiFileEventCommand command);

  void enqueueCleanup(EmojiFileCleanupEventCommand command);
}
