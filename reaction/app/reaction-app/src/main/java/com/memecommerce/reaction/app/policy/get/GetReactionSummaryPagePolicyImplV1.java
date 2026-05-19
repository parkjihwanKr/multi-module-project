package com.memecommerce.reaction.app.policy.get;

import com.memecommerce.comment.port.usecase.snapshot.CommentSnapshot;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.port.usecase.request.GetReactionSummaryPageRequest;

public class GetReactionSummaryPagePolicyImplV1 implements GetReactionSummaryPagePolicy{

  public void validate(
      PostSnapshot postSnapshot,
      CommentSnapshot commentSnapshot,
      GetReactionSummaryPageRequest request) {
    if (request == null
        || request.getTargetType() == null
        || request.getTargetId() == null
        || request.getTargetId().isBlank()
        || request.getEmojiType() == null
        || request.getSort() == null
        || request.getPageRequest() == null) {
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
    }

    if (request.getTargetType() == ReactionTargetType.POST) {
      if (postSnapshot == null
          || !request.getTargetId().equals(postSnapshot.getId())
          || commentSnapshot != null) {
        throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
      }
      return;
    }

    if (request.getTargetType() == ReactionTargetType.COMMENT) {
      if (commentSnapshot == null
          || !request.getTargetId().equals(commentSnapshot.getId())
          || postSnapshot != null) {
        throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
      }
      return;
    }

    throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
  }
}
