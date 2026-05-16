package com.memecommerce.comment.infra.validator;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.port.usecase.query.GetCommentPageQuery;

public class CommentValidator {
  public CommentValidator(){}

  public void validateGetCommentPage(GetCommentPageQuery query) {
    if (query == null || query.getPageRequest() == null) {
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);
    }
    requireNonBlank(query.getPostId());
  }

  public void validateCreate(Comment comment) {
    if (comment == null)
      throw new CommentCustomException(CommentExceptionCode.INVALID_ARGUMENT);

    requireNonBlank(comment.getId());
    requireNonBlank(comment.getPostId());
    requireNonBlank(comment.getUserSub());
    requireNonBlank(comment.getContent());
    if (comment.getCreatedAt() == null || comment.getUpdatedAt() == null) {
      throw new CommentCustomException(CommentExceptionCode.INVALID_ARGUMENT);
    }
  }

  private static void requireNonBlank(String value) {
    if (value == null || value.isBlank()) {
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);
    }
  }
}
