package com.memecommerce.emoji.port.repository;

import com.memecommerce.emoji.domain.entity.Emoji;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiCommand;
import java.time.Instant;

public interface EmojiAtomicRepositoryV1 {
  void create(Emoji emoji);
  Emoji patch(PatchEmojiCommand command, Instant now);
  Emoji approve(String id, Instant now);
  void softDelete(String id, Instant now);
  void restore(String id, Instant now);
}
