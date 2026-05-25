package com.memecommerce.reaction.port.usecase.sqs.event;

import com.memecommerce.common.contract.ValidationAssert;

public record CommentReactionCleanupQueueMessage(String commentId) {

  public CommentReactionCleanupQueueMessage {
    ValidationAssert.requireNonBlank("commentId", commentId);
  }

  public static CommentReactionCleanupQueueMessage of(String commentId) {
    return new CommentReactionCleanupQueueMessage(commentId);
  }
}
