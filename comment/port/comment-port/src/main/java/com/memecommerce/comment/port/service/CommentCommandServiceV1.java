package com.memecommerce.comment.port.service;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.usecase.command.CreateCommentCommand;

public interface CommentCommandServiceV1 {
  Comment create(CreateCommentCommand command);
  void deleteById(String id);
}
