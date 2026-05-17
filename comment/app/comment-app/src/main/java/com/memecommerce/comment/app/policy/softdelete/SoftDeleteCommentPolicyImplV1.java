package com.memecommerce.comment.app.policy.softdelete;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.port.usecase.request.SoftDeleteCommentRequest;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.Objects;

public class SoftDeleteCommentPolicyImplV1 implements SoftDeleteCommentPolicy{
  private static final String ADMIN = "ADMIN";
  private static final String ROLE_ADMIN = "ROLE_ADMIN";

  @Override
  public void validate(
      Comment comment, SoftDeleteCommentRequest request,
      UserIdentitySnapshot userIdentitySnapshot, String role) {
    if (comment == null || request == null || userIdentitySnapshot == null)
      throw new CommentCustomException(CommentExceptionCode.DELETE_CONTEXT_REQUIRED);

    boolean isOwner = Objects.equals(comment.getUserSub(), userIdentitySnapshot.getSub());
    boolean isAdmin = isAdmin(userIdentitySnapshot.getRole()) && isAdmin(role);
    if (!isOwner && !isAdmin)
      throw new CommentCustomException(CommentExceptionCode.DELETE_NOT_AUTHOR_OR_ADMIN);
  }

  private boolean isAdmin(String role) {
    return ADMIN.equals(role) || ROLE_ADMIN.equals(role);
  }
}
