package com.memecommerce.post.infra.export.service;

import com.memecommerce.post.infra.export.repository.PostCommandOutboundDdbAdapterV1;
import com.memecommerce.post.port.export.service.PostCommandOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostCommandOutboundPortImplV1 implements PostCommandOutboundPortV1 {
  private final PostCommandOutboundDdbAdapterV1 adapter;

  @Override
  public void increaseCommentCount(String postId) {
    adapter.increaseCommentCount(postId);
  }

  @Override
  public void decreaseCommentCount(String postId) {
    adapter.decreaseCommentCount(postId);
  }

  @Override
  public void increaseReactionCount(String postId) {
    adapter.increaseReactionCount(postId);
  }

  @Override
  public void decreaseReactionCount(String postId) {
    adapter.decreaseReactionCount(postId);
  }
}
