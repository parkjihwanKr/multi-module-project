package com.memecommerce.comment.port.repository;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.usecase.command.PatchCommentCommand;
import com.memecommerce.comment.port.usecase.command.PatchReplyCommand;
import com.memecommerce.comment.port.usecase.command.SoftDeleteCommentCommand;
import java.time.Instant;

public interface CommentTxnRepositoryV1 {
  void create(Comment comment);
  void deleteById(String id);
  void softDelete(SoftDeleteCommentCommand command, Instant now);
  Comment patch(PatchCommentCommand command, Instant now);
  void createReplyAndIncreaseReplyCount(Comment reply, Instant now);
  void deleteReplyAndDecreaseReplyCount(Comment reply, Instant now);
  Comment patchReply(PatchReplyCommand command, Instant now);
  void increaseReactionCount(String id, Instant now);
  void decreaseReactionCount(String id, Instant now);
}
