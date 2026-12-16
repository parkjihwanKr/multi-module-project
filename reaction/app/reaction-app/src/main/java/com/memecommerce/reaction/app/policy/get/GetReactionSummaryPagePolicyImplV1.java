package com.memecommerce.reaction.app.policy.get;

import com.memecommerce.comment.port.export.snapshot.CommentSnapshot;
import com.memecommerce.post.port.export.snapshot.PostSnapshot;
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

    if (request.getTargetType() == ReactionTargetType.CATALOG_COMMENT) {
      if (commentSnapshot == null || !request.getTargetId().equals(commentSnapshot.getId())
          || !commentSnapshot.isVisibleCatalogComment()) {
        throw new ReactionCustomException(ReactionExceptionCode.NOT_FOUND);
      }
      return;
    }
    validatePostAvailable(postSnapshot);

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
          || !request.getTargetId().equals(commentSnapshot.getId())) {
        throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
      }
      return;
    }

    throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
  }

  private void validatePostAvailable(PostSnapshot postSnapshot) {
    if (postSnapshot == null || postSnapshot.isDeleted()) {
      throw new ReactionCustomException(ReactionExceptionCode.POST_DELETED_REQUEST_FORBIDDEN);
    }
  }
}
