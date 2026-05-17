package com.memecommerce.comment.app.policy.create;

import com.memecommerce.comment.app.policy.CommentContentPolicy;
import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.port.usecase.request.CreateReplyRequest;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateReplyPolicyImplV1 implements CreateReplyPolicy{

  private final CommentContentPolicy commentContentPolicy;

  @Override
  public void validate(
      UserIdentitySnapshot userIdentitySnapshot, Comment comment,
      CreateReplyRequest request) {
    if (userIdentitySnapshot == null || comment == null || request == null) {
      throw new CommentCustomException(CommentExceptionCode.CREATE_REPLY_CONTEXT_REQUIRED);
    }

    if (!request.getSub().equals(userIdentitySnapshot.getSub())) {
      throw new CommentCustomException(CommentExceptionCode.CREATE_REPLY_REQUESTER_MISMATCH);
    }

    if (!request.getCommentId().equals(comment.getId())) {
      throw new CommentCustomException(CommentExceptionCode.CREATE_REPLY_CONTEXT_REQUIRED);
    }

    commentContentPolicy.validateContent(request.getContent());
  }
}
