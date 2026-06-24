package com.memecommerce.comment.app.policy.patch;

import com.memecommerce.comment.app.policy.CommentContentPolicy;
import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.port.usecase.request.PatchCommentRequest;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.util.Objects;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PatchCommentPolicyImplV1 implements PatchCommentPolicy{
  private final CommentContentPolicy commentContentPolicy;

  @Override
  public void validate(
      UserIdentitySnapshot userIdentitySnapshot,
      Comment comment, PatchCommentRequest request, PostSnapshot postSnapshot) {
    if (userIdentitySnapshot == null || comment == null || request == null)
      throw new CommentCustomException(CommentExceptionCode.PATCH_CONTEXT_REQUIRED);

    validatePostAvailable(postSnapshot);

    if (!Objects.equals(comment.getId(), request.getId()))
      throw new CommentCustomException(CommentExceptionCode.PATCH_COMMENT_ID_MISMATCH);

    if (!Objects.equals(request.getSub(), userIdentitySnapshot.getSub()))
      throw new CommentCustomException(CommentExceptionCode.PATCH_REQUESTER_MISMATCH);

    if (!Objects.equals(comment.getUserSub(), userIdentitySnapshot.getSub()))
      throw new CommentCustomException(CommentExceptionCode.PATCH_NOT_AUTHOR);

    commentContentPolicy.validateContent(request.getContent());
  }

  private void validatePostAvailable(PostSnapshot postSnapshot) {
    if (postSnapshot == null || postSnapshot.isDeleted()) {
      throw new CommentCustomException(CommentExceptionCode.POST_DELETED_REQUEST_FORBIDDEN);
    }
  }
}
