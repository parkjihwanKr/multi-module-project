package com.memecommerce.emoji.port.repository;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackImageCommand;
import com.memecommerce.emoji.port.usecase.command.ReplacePrimaryEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.SoftDeleteEmojiPackTxnCommand;
import java.time.Instant;

public interface EmojiAtomicRepositoryV1 {
  EmojiPack patch(PatchEmojiPackCommand patchEmojiPackCommand, Instant now);
  EmojiPack approve(ApproveEmojiPackCommand approveEmojiPackCommand, Instant now);
  void softDelete(SoftDeleteEmojiPackTxnCommand command, Instant now);
  void restore(SoftDeleteEmojiPackTxnCommand command, Instant now);
  EmojiImageRef patchImage(PatchEmojiPackImageCommand command, Instant now);
  EmojiImageRef replacePrimaryImage(ReplacePrimaryEmojiImageCommand command, Instant now);
}
