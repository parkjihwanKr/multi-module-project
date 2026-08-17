package com.memecommerce.emoji.infra.export.service;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.infra.export.repository.EmojiCommandOutboundDdbAdapterV1;
import com.memecommerce.emoji.port.export.service.EmojiCommandOutboundPortV1;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import com.memecommerce.emoji.port.export.usecase.command.PatchEmojiPackStatusCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiCommandOutboundPortImplV1 implements EmojiCommandOutboundPortV1 {
  private final EmojiCommandOutboundDdbAdapterV1 adapter;
  private final Clock clock;

  @Override
  public EmojiPackSnapshot patchOnSaleStatus(PatchEmojiPackStatusCommand command){
    return toSnapshot(adapter.patchStatus(command, Instant.now(clock)));
  }

  @Override
  public EmojiPackSnapshot patchSaleEndedStatus(PatchEmojiPackStatusCommand command) {
    return toSnapshot(adapter.patchStatus(command, Instant.now(clock)));
  }

  private EmojiPackSnapshot toSnapshot(EmojiPack emojiPack){
    return EmojiPackSnapshot.from(emojiPack);
  }
}
