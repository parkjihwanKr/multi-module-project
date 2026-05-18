package com.memecommerce.comment.infra.export;

import com.memecommerce.comment.port.export.CommentCommandOutboundPortV1;
import com.memecommerce.comment.port.repository.CommentAtomicRepositoryV1;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommentCommandOutboundPortImplV1 implements CommentCommandOutboundPortV1 {

  private final Clock clock;
  private final CommentAtomicRepositoryV1 atomicRepository;

  @Override
  public void increaseReactionCount(String id) {
    atomicRepository.increaseReactionCount(id, getNow());
  }

  @Override
  public void decreaseReactionCount(String id) {
    atomicRepository.decreaseReactionCount(id, getNow());
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
