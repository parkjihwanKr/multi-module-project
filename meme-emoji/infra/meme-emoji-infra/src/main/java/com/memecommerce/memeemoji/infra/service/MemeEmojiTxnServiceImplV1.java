package com.memecommerce.memeemoji.infra.service;

import com.memecommerce.memeemoji.port.repository.MemeEmojiTxnRepositoryV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiTxnServiceV1;
import com.memecommerce.memeemoji.port.usecase.command.txn.ApproveMemeEmojiDraftTxnCommand;
import com.memecommerce.memeemoji.port.usecase.result.ApproveMemeEmojiTxnResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiTxnServiceImplV1 implements MemeEmojiTxnServiceV1 {

  private final Clock clock;
  private final MemeEmojiTxnRepositoryV1 txnRepository;

  @Override
  public ApproveMemeEmojiTxnResult approveDraft(ApproveMemeEmojiDraftTxnCommand command){
    return txnRepository.approveDraft(command, getNow());
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
