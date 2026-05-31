package com.memecommerce.comment.port.usecase.query;

import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetReplyPageQuery {
  private final String commentId;
  private final PageRequest<G> pageRequest;

  @Builder
  private GetReplyPageQuery(String commentId, PageRequest<G> pageRequest) {
    this.commentId = ValidationAssert.requireNonBlank("commentId", commentId);
    if (pageRequest == null)
      throw new CommentCustomException(
          CommentExceptionCode.VALIDATION_GET_COMMENT_PAGE_CONTEXT_REQUIRED);
    this.pageRequest = pageRequest;
  }

  public static GetReplyPageQuery of(String commentId, PageRequest<G> pageRequest) {
    return GetReplyPageQuery.builder()
        .commentId(commentId)
        .pageRequest(pageRequest)
        .build();
  }
}
