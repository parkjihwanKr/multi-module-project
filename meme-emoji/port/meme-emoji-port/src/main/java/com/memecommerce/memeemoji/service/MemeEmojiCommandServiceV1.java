package com.memecommerce.memeemoji.service;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.DeleteMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.PatchMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiFinalCommand;

public interface MemeEmojiCommandServiceV1 {
  MemeEmoji createDraft(CreateMemeEmojiDraftCommand command);
  MemeEmoji patch(PatchMemeEmojiCommand command);
  MemeEmoji approveDraft(ApproveMemeEmojiDraftCommand command);
  MemeEmoji rejectDraft(RejectMemeEmojiDraftCommand command);
  MemeEmoji create(CreateMemeEmojiCommand command);
  MemeEmoji approveFinal(ApproveMemeEmojiFinalCommand command);
  MemeEmoji rejectFinal(RejectMemeEmojiFinalCommand command);
  void softDelete(DeleteMemeEmojiCommand command);
  void restore(DeleteMemeEmojiCommand command);
}
