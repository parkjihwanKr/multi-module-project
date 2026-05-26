package com.memecommerce.reaction.app;

import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.port.app.ReactionCleanupApplicationServiceV1;
import com.memecommerce.reaction.port.service.ReactionQueryServiceV1;
import com.memecommerce.reaction.port.service.ReactionTxnServiceV1;
import com.memecommerce.reaction.port.usecase.sqs.event.CommentReactionCleanupQueueMessage;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReactionCleanupApplicationServiceImplV1
    implements ReactionCleanupApplicationServiceV1 {

  private final ReactionQueryServiceV1 queryService;
  private final ReactionTxnServiceV1 txnService;

  @Override
  public void cleanupCommentReactions(CommentReactionCleanupQueueMessage message) {
    if (message == null)
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);

    List<Reaction> reactions =
        queryService.findByTarget(ReactionTargetType.COMMENT, message.commentId());

    for (Reaction reaction : reactions) hardDelete(reaction);
  }

  private void hardDelete(Reaction reaction) {
    try {
      txnService.deleteUnique(reaction);
    } catch (ReactionCustomException e) {
      if (e.getCode() == ReactionExceptionCode.NOT_FOUND) return;
      throw e;
    }
  }
}
