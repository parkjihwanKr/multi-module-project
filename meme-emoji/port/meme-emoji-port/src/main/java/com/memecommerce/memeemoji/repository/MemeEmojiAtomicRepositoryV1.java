package com.memecommerce.memeemoji.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.DeleteMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.PatchMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiFinalCommand;
import java.time.Instant;

public interface MemeEmojiAtomicRepositoryV1 {
  void createDraft(MemeEmoji memeEmoji);
  MemeEmoji patch(PatchMemeEmojiCommand command, Instant now);
  MemeEmoji approveDraft(ApproveMemeEmojiDraftCommand command, Instant now);
  MemeEmoji rejectDraft(RejectMemeEmojiDraftCommand command, Instant now);
  MemeEmoji create(CreateMemeEmojiCommand command, Instant now);
  MemeEmoji approveFinal(ApproveMemeEmojiFinalCommand command, Instant now);
  MemeEmoji rejectFinal(RejectMemeEmojiFinalCommand command, Instant now);
  void softDelete(DeleteMemeEmojiCommand command, Instant now);
  void restore(DeleteMemeEmojiCommand command, Instant now);
}
