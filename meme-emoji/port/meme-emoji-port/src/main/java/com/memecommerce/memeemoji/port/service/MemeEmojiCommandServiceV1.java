package com.memecommerce.memeemoji.port.service;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.port.usecase.command.ApproveMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.command.ApproveMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.port.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.command.DeleteMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.PatchMemeEmojiFinalImageCommand;
import com.memecommerce.memeemoji.port.usecase.command.PatchMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.RejectMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.command.RejectMemeEmojiFinalCommand;

public interface MemeEmojiCommandServiceV1 {
  MemeEmojiPack createDraft(CreateMemeEmojiDraftCommand command);
  MemeEmojiPack patch(PatchMemeEmojiCommand command);
  MemeEmojiPack patchFinalImage(PatchMemeEmojiFinalImageCommand command);
  MemeEmojiPack approveDraft(ApproveMemeEmojiDraftCommand command);
  MemeEmojiPack rejectDraft(RejectMemeEmojiDraftCommand command);
  MemeEmojiPack create(CreateMemeEmojiCommand command);
  MemeEmojiPack approveFinal(ApproveMemeEmojiFinalCommand command);
  MemeEmojiPack rejectFinal(RejectMemeEmojiFinalCommand command);
  void softDelete(DeleteMemeEmojiCommand command);
  void restore(DeleteMemeEmojiCommand command);
}
