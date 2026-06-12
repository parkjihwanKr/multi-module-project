package com.memecommerce.memeemoji.port.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.port.usecase.command.ApproveMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.command.ApproveMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.port.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.DeleteMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.PatchMemeEmojiFinalImageCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.PatchMemeEmojiTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.RejectMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.command.RejectMemeEmojiFinalCommand;
import java.time.Instant;

public interface MemeEmojiAtomicRepositoryV1 {
  void createDraft(MemeEmojiPack memeEmojiPack);
  MemeEmojiPack patch(PatchMemeEmojiTxnCommand command, Instant now);
  MemeEmojiPack patchFinalImage(PatchMemeEmojiFinalImageCommand command, Instant now);
  MemeEmojiPack approveDraft(ApproveMemeEmojiDraftCommand command, Instant now);
  MemeEmojiPack rejectDraft(RejectMemeEmojiDraftCommand command, Instant now);
  MemeEmojiPack create(CreateMemeEmojiCommand command, Instant now);
  MemeEmojiPack approveFinal(ApproveMemeEmojiFinalCommand command, Instant now);
  MemeEmojiPack rejectFinal(RejectMemeEmojiFinalCommand command, Instant now);
  void softDelete(DeleteMemeEmojiCommand command, Instant now);
  void restore(DeleteMemeEmojiCommand command, Instant now);
}
