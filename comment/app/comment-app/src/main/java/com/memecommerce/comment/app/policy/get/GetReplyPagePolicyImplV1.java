package com.memecommerce.comment.app.policy.get;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.port.usecase.request.GetReplyPageRequest;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.util.Objects;

public class GetReplyPagePolicyImplV1 implements GetReplyPagePolicy {
  @Override
  public void validate(
      UserIdentitySnapshot userIdentitySnapshot, Comment comment,
      GetReplyPageRequest request, PostSnapshot postSnapshot) {
    if (userIdentitySnapshot == null || comment == null || request == null)
      throw new CommentCustomException(CommentExceptionCode.GET_REPLY_PAGE_CONTEXT_REQUIRED);

    validatePostAvailable(postSnapshot);

    if (!Objects.equals(request.getSub(), userIdentitySnapshot.getSub()))
      throw new CommentCustomException(CommentExceptionCode.GET_REPLY_PAGE_REQUESTER_MISMATCH);
  }

  private void validatePostAvailable(PostSnapshot postSnapshot) {
    if (postSnapshot == null || postSnapshot.isDeleted()) {
      throw new CommentCustomException(CommentExceptionCode.POST_DELETED_REQUEST_FORBIDDEN);
    }
  }
}
