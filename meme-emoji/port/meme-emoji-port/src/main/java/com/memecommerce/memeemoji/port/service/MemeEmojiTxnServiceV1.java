package com.memecommerce.memeemoji.port.service;

import com.memecommerce.memeemoji.port.usecase.command.txn.ApproveMemeEmojiDraftTxnCommand;
import com.memecommerce.memeemoji.port.usecase.result.ApproveMemeEmojiTxnResult;

public interface MemeEmojiTxnServiceV1 {
  ApproveMemeEmojiTxnResult approveDraft(ApproveMemeEmojiDraftTxnCommand command);
}
