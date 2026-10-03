package com.memecommerce.file.port.event.service;

import com.memecommerce.file.port.event.usecase.command.CreateMemeEmojiFileEventCommand;
import com.memecommerce.file.port.event.usecase.result.MemeEmojiFileEventSnapshot;
import java.util.List;

public interface MemeEmojiFileEventServiceV1 {
  List<MemeEmojiFileEventSnapshot> createMemeEmojiImageFiles(
      CreateMemeEmojiFileEventCommand command);
}
