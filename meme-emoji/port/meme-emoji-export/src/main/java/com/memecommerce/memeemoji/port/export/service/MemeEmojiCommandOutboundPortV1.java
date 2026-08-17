package com.memecommerce.memeemoji.port.export.service;

import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.memeemoji.port.export.usecase.command.PatchMemeEmojiPackStatusCommand;

public interface MemeEmojiCommandOutboundPortV1 {
  MemeEmojiPackSnapshot patchOnSaleStatus(PatchMemeEmojiPackStatusCommand command);

  MemeEmojiPackSnapshot patchSaleEndedStatus(PatchMemeEmojiPackStatusCommand command);
}
