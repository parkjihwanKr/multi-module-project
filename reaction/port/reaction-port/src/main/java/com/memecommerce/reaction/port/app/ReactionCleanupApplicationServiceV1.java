package com.memecommerce.reaction.port.app;

import com.memecommerce.reaction.port.usecase.sqs.event.CommentReactionCleanupQueueMessage;

public interface ReactionCleanupApplicationServiceV1 {
  void cleanupCommentReactions(CommentReactionCleanupQueueMessage message);
}
