package com.memecommerce.memeemoji.port.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.port.usecase.command.txn.ApproveMemeEmojiDraftTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.ApproveMemeEmojiFinalTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.PatchMemeEmojiTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.RejectMemeEmojiDraftTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.RejectMemeEmojiFinalTxnCommand;
import com.memecommerce.memeemoji.port.usecase.result.ApproveMemeEmojiTxnResult;
import com.memecommerce.memeemoji.port.usecase.result.PatchMemeEmojiPackTxnResult;
import com.memecommerce.memeemoji.port.usecase.result.RejectMemeEmojiTxnResult;
import java.time.Instant;

public interface MemeEmojiTxnRepositoryV1 {
  void createDraft(
      MemeEmojiPack memeEmojiPack, String catalogOutboxId, String catalogPayloadToJson);
  PatchMemeEmojiPackTxnResult patch(PatchMemeEmojiTxnCommand command, Instant now);
  ApproveMemeEmojiTxnResult approveDraft(
      ApproveMemeEmojiDraftTxnCommand command, Instant now);
  RejectMemeEmojiTxnResult rejectDraft(
      RejectMemeEmojiDraftTxnCommand command, Instant now);
  ApproveMemeEmojiTxnResult approveFinal(
      ApproveMemeEmojiFinalTxnCommand command, Instant now);
  RejectMemeEmojiTxnResult rejectFinal(
      RejectMemeEmojiFinalTxnCommand command, Instant now);
}
