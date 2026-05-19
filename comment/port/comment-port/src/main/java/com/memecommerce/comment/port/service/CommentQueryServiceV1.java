package com.memecommerce.comment.port.service;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.usecase.query.GetCommentPageQuery;
import com.memecommerce.comment.port.usecase.query.GetReplyPageQuery;
import com.memecommerce.comment.port.usecase.result.GetCommentSummaryResult;
import com.memecommerce.common.pagination.PageResult;

public interface CommentQueryServiceV1 {
  PageResult<Comment> getPageByPostId(GetCommentPageQuery query);
  Comment getById(String id);
  PageResult<Comment> getReplyPageByCommentId(GetReplyPageQuery query);
  PageResult<GetCommentSummaryResult> getSummaryResultPage(
      GetCommentPageQuery query);
}
