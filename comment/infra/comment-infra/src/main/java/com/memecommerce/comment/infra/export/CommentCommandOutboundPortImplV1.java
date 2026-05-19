package com.memecommerce.comment.infra.export;

import com.memecommerce.comment.port.export.CommentCommandOutboundPortV1;
import com.memecommerce.comment.port.repository.CommentTxnRepositoryV1;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommentCommandOutboundPortImplV1 implements CommentCommandOutboundPortV1 {

  private final Clock clock;
  private final CommentTxnRepositoryV1 txnRepository;

  @Override
  public void increaseReactionCount(String id) {
    txnRepository.increaseReactionCount(id, getNow());
  }

  @Override
  public void decreaseReactionCount(String id) {
    txnRepository.decreaseReactionCount(id, getNow());
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
