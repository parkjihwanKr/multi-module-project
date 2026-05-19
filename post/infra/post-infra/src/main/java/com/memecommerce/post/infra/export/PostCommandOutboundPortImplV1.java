package com.memecommerce.post.infra.export;

import com.memecommerce.post.port.export.PostCommandOutboundPortV1;
import com.memecommerce.post.port.repository.PostTxnRepositoryV1;

public class PostCommandOutboundPortImplV1 implements PostCommandOutboundPortV1 {
  private final PostTxnRepositoryV1 txnRepository;

  public PostCommandOutboundPortImplV1(PostTxnRepositoryV1 txnRepository) {
    this.txnRepository = txnRepository;
  }

  @Override
  public void increaseCommentCount(String postId) {
    txnRepository.increaseCommentCount(postId);
  }

  @Override
  public void decreaseCommentCount(String postId) {
    txnRepository.decreaseCommentCount(postId);
  }

  @Override
  public void increaseReactionCount(String postId) {
    txnRepository.increaseReactionCount(postId);
  }

  @Override
  public void decreaseReactionCount(String postId) {
    txnRepository.decreaseReactionCount(postId);
  }
}
