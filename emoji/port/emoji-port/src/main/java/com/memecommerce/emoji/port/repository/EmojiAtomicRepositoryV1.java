package com.memecommerce.emoji.port.repository;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackImageCommand;
import com.memecommerce.emoji.port.usecase.command.ReplacePrimaryEmojiImageCommand;
import java.time.Instant;

public interface EmojiAtomicRepositoryV1 {
  void create(EmojiPack emojiPack);
  EmojiPack patch(PatchEmojiPackCommand patchEmojiPackCommand, Instant now);
  EmojiPack approve(ApproveEmojiPackCommand approveEmojiPackCommand, Instant now);
  void softDelete(String id, Instant now);
  void restore(String id, Instant now);
  EmojiImageRef patchImage(PatchEmojiPackImageCommand command, Instant now);
  EmojiImageRef replacePrimaryImage(ReplacePrimaryEmojiImageCommand command, Instant now);
}
