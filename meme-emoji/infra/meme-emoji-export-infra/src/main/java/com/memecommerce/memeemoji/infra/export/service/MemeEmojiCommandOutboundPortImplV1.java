package com.memecommerce.memeemoji.infra.export.service;

import com.memecommerce.memeemoji.infra.export.repository.MemeEmojiCommandOutboundDdbAdapterV1;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiCommandOutboundPortV1;
import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.memeemoji.port.export.usecase.command.PatchMemeEmojiPackStatusCommand;
import com.memecommerce.memeemoji.port.export.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.export.usecase.command.PatchMemeEmojiPackOwnerNicknameCommand;
import com.memecommerce.memeemoji.port.export.usecase.command.SubmitMemeEmojiFinalsCommand;
import com.memecommerce.memeemoji.port.export.usecase.command.ConfirmMemeEmojiRegistrationPaymentCommand;
import java.time.Clock;
import java.time.Instant;
public class MemeEmojiCommandOutboundPortImplV1 implements MemeEmojiCommandOutboundPortV1 {

  private final MemeEmojiCommandOutboundDdbAdapterV1 adapter;
  private final Clock clock;
  public MemeEmojiCommandOutboundPortImplV1(
      MemeEmojiCommandOutboundDdbAdapterV1 adapter, Clock clock) {
    this.adapter = adapter;
    this.clock = clock;
  }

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

  @Override
  public void patchOwnerNickname(PatchMemeEmojiPackOwnerNicknameCommand command) {
    adapter.patchOwnerNickname(command, Instant.now(clock));
  }

  @Override
  public void submitFinals(SubmitMemeEmojiFinalsCommand command) {
    adapter.submitFinals(command, Instant.now(clock));
  }

  @Override
  public void confirmRegistrationPayment(ConfirmMemeEmojiRegistrationPaymentCommand command) {
    adapter.confirmRegistrationPayment(command, Instant.now(clock));
  }

  private static MemeEmojiPackSnapshot toSnapshot(MemeEmojiPack memeEmojiPack) {
    return MemeEmojiPackSnapshot.from(memeEmojiPack);
  }
}
