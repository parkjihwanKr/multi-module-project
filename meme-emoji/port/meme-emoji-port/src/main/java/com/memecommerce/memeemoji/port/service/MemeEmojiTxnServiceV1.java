package com.memecommerce.memeemoji.port.service;

import com.memecommerce.memeemoji.port.usecase.command.txn.ApproveMemeEmojiDraftTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.ApproveMemeEmojiFinalTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.RejectMemeEmojiDraftTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.RejectMemeEmojiFinalTxnCommand;
import com.memecommerce.memeemoji.port.usecase.result.ApproveMemeEmojiTxnResult;
import com.memecommerce.memeemoji.port.usecase.result.RejectMemeEmojiTxnResult;

public interface MemeEmojiTxnServiceV1 {
  ApproveMemeEmojiTxnResult approveDraft(ApproveMemeEmojiDraftTxnCommand command);
  RejectMemeEmojiTxnResult rejectDraft(RejectMemeEmojiDraftTxnCommand command);
  ApproveMemeEmojiTxnResult approveFinal(ApproveMemeEmojiFinalTxnCommand command);
  RejectMemeEmojiTxnResult rejectFinal(RejectMemeEmojiFinalTxnCommand command);
}
