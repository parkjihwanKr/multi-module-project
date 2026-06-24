package com.memecommerce.comment.app.policy.harddelete;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.port.usecase.request.HardDeleteReplyRequest;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.util.Objects;

public class HardDeleteReplyPolicyImplV1 implements HardDeleteReplyPolicy{
  private static final String ADMIN = "ADMIN";

  public void validate(
      UserIdentitySnapshot userIdentitySnapshot,
      Comment reply, HardDeleteReplyRequest request, PostSnapshot postSnapshot) {
    if (userIdentitySnapshot == null || reply == null || request == null) {
      throw new CommentCustomException(CommentExceptionCode.DELETE_CONTEXT_REQUIRED);
    }

    validatePostAvailable(postSnapshot);

    if (!Objects.equals(reply.getId(), request.getReplyId())) {
      throw new CommentCustomException(CommentExceptionCode.PATCH_COMMENT_ID_MISMATCH);
    }

    if (!Objects.equals(reply.getParentCommentId(), request.getCommentId())) {
      throw new CommentCustomException(CommentExceptionCode.PATCH_REPLY_PARENT_MISMATCH);
    }

    if (!Objects.equals(userIdentitySnapshot.getSub(), request.getSub())) {
      throw new CommentCustomException(CommentExceptionCode.PATCH_REQUESTER_MISMATCH);
    }

    if (Objects.equals(reply.getUserSub(), userIdentitySnapshot.getSub())) {
      return;
    }

    if (isAdmin(userIdentitySnapshot.getRole()) && isAdmin(request.getRole())) {
      return;
    }

    throw new CommentCustomException(CommentExceptionCode.DELETE_NOT_AUTHOR_OR_ADMIN);
  }

  private boolean isAdmin(String role) {
    return ADMIN.equals(role);
  }

  private void validatePostAvailable(PostSnapshot postSnapshot) {
    if (postSnapshot == null || postSnapshot.isDeleted()) {
      throw new CommentCustomException(CommentExceptionCode.POST_DELETED_REQUEST_FORBIDDEN);
    }
  }
}
