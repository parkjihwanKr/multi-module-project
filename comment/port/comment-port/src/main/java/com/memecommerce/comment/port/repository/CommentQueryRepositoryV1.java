package com.memecommerce.comment.port.repository;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.usecase.query.GetCommentPageQuery;
import com.memecommerce.comment.port.usecase.query.GetReplyPageQuery;
import com.memecommerce.common.pagination.PageResult;
import java.util.Optional;

public interface CommentQueryRepositoryV1 {
  PageResult<Comment> findPageByPostId(GetCommentPageQuery query);
  Optional<Comment> findById(String id);
  PageResult<Comment> findReplyPageByCommentId(GetReplyPageQuery query);
}
