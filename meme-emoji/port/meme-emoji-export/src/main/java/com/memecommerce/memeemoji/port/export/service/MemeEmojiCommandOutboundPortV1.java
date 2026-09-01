package com.memecommerce.memeemoji.port.export.service;

import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.memeemoji.port.export.usecase.command.PatchMemeEmojiPackStatusCommand;
import com.memecommerce.memeemoji.port.export.usecase.command.CreateMemeEmojiDraftCommand;

public interface MemeEmojiCommandOutboundPortV1 {
  void createDraft(CreateMemeEmojiDraftCommand command);
  MemeEmojiPackSnapshot patchOnSaleStatus(PatchMemeEmojiPackStatusCommand command);

  MemeEmojiPackSnapshot patchSaleEndedStatus(PatchMemeEmojiPackStatusCommand command);
}
