package com.memecommerce.reaction.app.policy.cancel;

import com.memecommerce.post.port.export.snapshot.PostSnapshot;
import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.port.usecase.request.CancelReactionRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public class CancelReactionPolicyImplV1 implements CancelReactionPolicy{

  @Override
  public void validate(
      UserIdentitySnapshot userIdentitySnapshot, Reaction reaction,
      CancelReactionRequest request, PostSnapshot postSnapshot) {
    if (userIdentitySnapshot == null || reaction == null || request == null) {
      throw new ReactionCustomException(ReactionExceptionCode.CANCEL_CONTEXT_REQUIRED);
    }

    if (reaction.getTargetType() != ReactionTargetType.CATALOG_COMMENT) {
      validatePostAvailable(postSnapshot);
    }

    if (!request.getId().equals(reaction.getId())) {
      throw new ReactionCustomException(ReactionExceptionCode.CANCEL_REACTION_MISMATCH);
    }

    if (!request.getSub().equals(userIdentitySnapshot.getSub())
        || !userIdentitySnapshot.getSub().equals(reaction.getUserSub())) {
      throw new ReactionCustomException(ReactionExceptionCode.CANCEL_REQUESTER_MISMATCH);
    }
  }

  private void validatePostAvailable(PostSnapshot postSnapshot) {
    if (postSnapshot == null || postSnapshot.isDeleted()) {
      throw new ReactionCustomException(ReactionExceptionCode.POST_DELETED_REQUEST_FORBIDDEN);
    }
  }
}
