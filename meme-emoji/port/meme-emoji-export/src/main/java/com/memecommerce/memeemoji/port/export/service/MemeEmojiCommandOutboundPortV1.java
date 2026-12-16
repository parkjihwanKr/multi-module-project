package com.memecommerce.memeemoji.port.export.service;

import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.memeemoji.port.export.usecase.command.PatchMemeEmojiPackStatusCommand;
import com.memecommerce.memeemoji.port.export.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.export.usecase.command.PatchMemeEmojiPackOwnerNicknameCommand;
import com.memecommerce.memeemoji.port.export.usecase.command.SubmitMemeEmojiFinalsCommand;
import com.memecommerce.memeemoji.port.export.usecase.command.ConfirmMemeEmojiRegistrationPaymentCommand;

public interface MemeEmojiCommandOutboundPortV1 {
  void createDraft(CreateMemeEmojiDraftCommand command);
  MemeEmojiPackSnapshot patchOnSaleStatus(PatchMemeEmojiPackStatusCommand command);
  MemeEmojiPackSnapshot patchSaleEndedStatus(PatchMemeEmojiPackStatusCommand command);
  void patchOwnerNickname(PatchMemeEmojiPackOwnerNicknameCommand command);
  void submitFinals(SubmitMemeEmojiFinalsCommand command);
  void confirmRegistrationPayment(ConfirmMemeEmojiRegistrationPaymentCommand command);
}
