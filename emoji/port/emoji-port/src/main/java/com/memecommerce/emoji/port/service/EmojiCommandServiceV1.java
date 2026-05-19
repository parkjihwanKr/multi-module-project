package com.memecommerce.emoji.port.service;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackCommand;

public interface EmojiCommandServiceV1 {
  EmojiPack create(CreateEmojiPackCommand command);
  EmojiPack patch(PatchEmojiPackCommand command);
  EmojiPack approve(String id);
  void softDelete(String id);
  void restore(String id);
}
