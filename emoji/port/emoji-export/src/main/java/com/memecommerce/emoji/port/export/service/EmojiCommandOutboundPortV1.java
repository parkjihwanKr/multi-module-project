package com.memecommerce.emoji.port.export.service;

import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import com.memecommerce.emoji.port.export.usecase.command.PatchEmojiPackStatusCommand;

public interface EmojiCommandOutboundPortV1 {
  EmojiPackSnapshot patchOnSaleStatus(PatchEmojiPackStatusCommand command);
  EmojiPackSnapshot patchSaleEndedStatus(PatchEmojiPackStatusCommand command);
}
