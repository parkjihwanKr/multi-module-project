package com.memecommerce.comment.app.policy.softdelete;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.port.usecase.request.SoftDeleteReplyRequest;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.Objects;

public class SoftDeleteReplyPolicyImplV1 implements SoftDeleteReplyPolicy{
  private static final String ADMIN = "ADMIN";
  private static final String ROLE_ADMIN = "ROLE_ADMIN";

  @Override
  public void validate(
      Comment comment, SoftDeleteReplyRequest request,
      UserIdentitySnapshot userIdentitySnapshot, String role) {
    if (comment == null || request == null || userIdentitySnapshot == null) {
      throw new CommentCustomException(CommentExceptionCode.DELETE_CONTEXT_REQUIRED);
    }

    if (!Objects.equals(comment.getId(), request.getId())) {
      throw new CommentCustomException(CommentExceptionCode.PATCH_COMMENT_ID_MISMATCH);
    }

    if (!Objects.equals(comment.getParentCommentId(), request.getCommentParentId())) {
      throw new CommentCustomException(CommentExceptionCode.PATCH_REPLY_PARENT_MISMATCH);
    }

    if (!Objects.equals(request.getSub(), userIdentitySnapshot.getSub())) {
      throw new CommentCustomException(CommentExceptionCode.PATCH_REQUESTER_MISMATCH);
    }

    if (Objects.equals(comment.getUserSub(), userIdentitySnapshot.getSub())) {
      return;
    }

    if (isAdmin(userIdentitySnapshot.getRole()) && isAdmin(role)) {
      return;
    }

    throw new CommentCustomException(CommentExceptionCode.DELETE_NOT_AUTHOR_OR_ADMIN);
  }

  private boolean isAdmin(String role) {
    return ADMIN.equals(role) || ROLE_ADMIN.equals(role);
  }
}
