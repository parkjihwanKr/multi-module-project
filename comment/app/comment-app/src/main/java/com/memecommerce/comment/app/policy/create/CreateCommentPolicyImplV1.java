package com.memecommerce.comment.app.policy.create;

import com.memecommerce.comment.app.policy.CommentContentPolicy;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.post.port.policy.PostAccessPolicy;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateCommentPolicyImplV1 implements CreateCommentPolicy {

  private final CommentContentPolicy commentContentPolicy;

  @Override
  public void validate(String accessLevel, String role, String content) {
    validateAccess(accessLevel, role);
    commentContentPolicy.validateContent(content);
  }

  private void validateAccess(String accessLevel, String role){
    PostAccessPolicy.validateAccess(accessLevel, role, this::toCommentException);
  }

  private CommentCustomException toCommentException(PostAccessPolicy.Failure failure) {
    return switch (failure) {
      case SELLER_POST_USER_FORBIDDEN -> new CommentCustomException(
          CommentExceptionCode.CREATE_SELLER_POST_USER_FORBIDDEN);
      case ADMIN_POST_NON_ADMIN_FORBIDDEN -> new CommentCustomException(
          CommentExceptionCode.CREATE_ADMIN_POST_NON_ADMIN_FORBIDDEN);
      case NOT_EXIST_ACCESS_LEVEL -> new CommentCustomException(
          CommentExceptionCode.NOT_EXIST_ACCESS_LEVEL);
    };
  }
}
