package com.memecommerce.memeemoji.infra.export.service;

import com.memecommerce.memeemoji.infra.export.repository.MemeEmojiCommandOutboundDdbAdapterV1;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiCommandOutboundPortV1;
import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.memeemoji.port.export.usecase.command.PatchMemeEmojiPackStatusCommand;
import com.memecommerce.memeemoji.port.export.usecase.command.CreateMemeEmojiDraftCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiCommandOutboundPortImplV1 implements MemeEmojiCommandOutboundPortV1 {

  private final MemeEmojiCommandOutboundDdbAdapterV1 adapter;
  private final Clock clock;

  @Override
  public void createDraft(CreateMemeEmojiDraftCommand command) {
    adapter.createDraft(command, Instant.now(clock));
  }

  @Override
  public MemeEmojiPackSnapshot patchOnSaleStatus(PatchMemeEmojiPackStatusCommand command) {
    return toSnapshot(adapter.patchStatus(command, Instant.now(clock)));
  }

  @Override
  public MemeEmojiPackSnapshot patchSaleEndedStatus(PatchMemeEmojiPackStatusCommand command) {
    return toSnapshot(adapter.patchStatus(command, Instant.now(clock)));
  }

  private static MemeEmojiPackSnapshot toSnapshot(MemeEmojiPack memeEmojiPack) {
    return MemeEmojiPackSnapshot.from(memeEmojiPack);
  }
}
