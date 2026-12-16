package com.memecommerce.emoji.port.export.service;

import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import com.memecommerce.emoji.port.export.usecase.command.CreateEmojiPackCommand;
import com.memecommerce.emoji.port.export.usecase.command.PatchEmojiPackStatusCommand;
import com.memecommerce.emoji.port.export.usecase.command.PatchEmojiPackOwnerNicknameCommand;

public interface EmojiCommandOutboundPortV1 {
  EmojiPackSnapshot create(CreateEmojiPackCommand command);
  EmojiPackSnapshot patchOnSaleStatus(PatchEmojiPackStatusCommand command);
  EmojiPackSnapshot patchScheduledOnSaleStatus(PatchEmojiPackStatusCommand command);
  EmojiPackSnapshot patchSaleEndedStatus(PatchEmojiPackStatusCommand command);
  void patchOwnerNickname(PatchEmojiPackOwnerNicknameCommand command);
}
