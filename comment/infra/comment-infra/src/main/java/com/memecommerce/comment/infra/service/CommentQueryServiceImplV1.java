package com.memecommerce.comment.infra.service;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.port.repository.CommentQueryRepositoryV1;
import com.memecommerce.comment.port.service.CommentQueryServiceV1;
import com.memecommerce.comment.port.usecase.query.GetCommentPageQuery;
import com.memecommerce.comment.port.usecase.query.GetReplyPageQuery;
import com.memecommerce.comment.port.usecase.result.GetCommentSummaryResult;
import com.memecommerce.common.pagination.PageResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommentQueryServiceImplV1 implements CommentQueryServiceV1 {

  private final CommentQueryRepositoryV1 commentQueryRepository;

  @Override
  public PageResult<Comment> getPageByPostId(GetCommentPageQuery query) {
    return commentQueryRepository.findPageByPostId(query);
  }

  @Override
  public Comment getById(String id) {
    return commentQueryRepository.findById(id).orElseThrow(
        ()-> new CommentCustomException(CommentExceptionCode.NOT_FOUND));
  }

  @Override
  public PageResult<Comment> getReplyPageByCommentId(GetReplyPageQuery query) {
    return commentQueryRepository.findReplyPageByCommentId(query);
  }

  @Override
  public PageResult<GetCommentSummaryResult> getSummaryResultPage(
      GetCommentPageQuery query) {
    return null;
  }
}
