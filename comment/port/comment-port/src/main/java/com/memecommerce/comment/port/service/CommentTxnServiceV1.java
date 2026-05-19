package com.memecommerce.comment.port.service;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.usecase.command.CreateCommentCommand;
import com.memecommerce.comment.port.usecase.command.CreateReplyCommand;
import com.memecommerce.comment.port.usecase.command.PatchCommentCommand;
import com.memecommerce.comment.port.usecase.command.PatchReplyCommand;
import com.memecommerce.comment.port.usecase.command.SoftDeleteCommentCommand;

public interface CommentTxnServiceV1 {
  Comment create(CreateCommentCommand command);
  void deleteById(String id);
  void softDelete(SoftDeleteCommentCommand command);
  Comment patch(PatchCommentCommand command);
  Comment createReply(CreateReplyCommand command);
  void deleteReply(Comment reply);
  Comment patchReply(PatchReplyCommand command);
}
