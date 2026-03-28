package com.memecommerce.emoji.port.service;

import com.memecommerce.emoji.domain.entity.Emoji;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiCommand;

public interface EmojiCommandServiceV1 {
  Emoji create(CreateEmojiCommand command);
  Emoji patch(PatchEmojiCommand command);
  Emoji approve(String id);
  void softDelete(String id);
  void restore(String id);
}
