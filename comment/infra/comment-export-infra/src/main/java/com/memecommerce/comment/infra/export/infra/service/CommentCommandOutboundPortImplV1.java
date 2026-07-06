package com.memecommerce.comment.infra.export.infra.service;

import com.memecommerce.comment.infra.export.infra.repository.CommentCommandOutboundDdbAdapterV1;
import com.memecommerce.comment.port.export.service.CommentCommandOutboundPortV1;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommentCommandOutboundPortImplV1 implements CommentCommandOutboundPortV1 {

  private final Clock clock;
  private final CommentCommandOutboundDdbAdapterV1 adapter;

  @Override
  public void increaseReactionCount(String id) {
    adapter.increaseReactionCount(id, getNow());
  }

  @Override
  public void decreaseReactionCount(String id) {
    adapter.decreaseReactionCount(id, getNow());
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
