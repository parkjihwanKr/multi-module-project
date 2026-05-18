package com.memecommerce.reaction.app;

import com.memecommerce.comment.port.export.CommentCommandOutboundPortV1;
import com.memecommerce.post.port.export.PostCommandOutboundPortV1;
import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.port.app.ReactionCompensateApplicationServiceV1;
import com.memecommerce.reaction.port.service.ReactionCommandServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReactionCompensateApplicationServiceImplV1
    implements ReactionCompensateApplicationServiceV1 {

  private final ReactionCommandServiceV1 commandService;
  private final PostCommandOutboundPortV1 postCommandOutboundPort;
  private final CommentCommandOutboundPortV1 commentCommandOutboundPort;

  @Override
  public void compensateCreate(Reaction reaction, RuntimeException originalException) {
    try {
      commandService.deleteById(reaction.getId());
    } catch (RuntimeException compensationException) {
      originalException.addSuppressed(compensationException);
    }
  }

  @Override
  public void compensateCancel(Reaction reaction, RuntimeException originalException) {
    try {
      increaseTargetReactionCount(reaction.getTargetType(), reaction.getTargetId());
    } catch (RuntimeException compensationException) {
      originalException.addSuppressed(compensationException);
    }
  }

  private void increaseTargetReactionCount(ReactionTargetType targetType, String targetId) {
    if (targetType == ReactionTargetType.POST) {
      postCommandOutboundPort.increaseReactionCount(targetId);
      return;
    }

    if (targetType == ReactionTargetType.COMMENT) {
      commentCommandOutboundPort.increaseReactionCount(targetId);
      return;
    }

    throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
  }
}
