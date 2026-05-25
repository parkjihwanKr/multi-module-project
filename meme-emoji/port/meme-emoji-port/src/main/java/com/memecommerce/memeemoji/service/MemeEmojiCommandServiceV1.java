package com.memecommerce.memeemoji.service;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.DeleteMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.PatchMemeEmojiFinalImageCommand;
import com.memecommerce.memeemoji.usecase.command.PatchMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiFinalCommand;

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
