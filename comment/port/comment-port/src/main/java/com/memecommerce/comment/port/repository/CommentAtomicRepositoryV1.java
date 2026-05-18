package com.memecommerce.comment.port.repository;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.usecase.command.IncreaseReplyCountCommand;
import com.memecommerce.comment.port.usecase.command.PatchCommentCommand;
import com.memecommerce.comment.port.usecase.command.PatchReplyCommand;
import com.memecommerce.comment.port.usecase.command.SoftDeleteCommentCommand;
import java.time.Instant;

public interface CommentAtomicRepositoryV1 {
  void create(Comment comment);
  void deleteById(String id);
  void softDelete(SoftDeleteCommentCommand command, Instant now);
  Comment patch(PatchCommentCommand command, Instant now);
  void createReply(Comment reply);
  void increaseReplyCount(
      IncreaseReplyCountCommand command, Instant now);
  Comment patchReply(PatchReplyCommand command, Instant now);
  void increaseReactionCount(String id, Instant now);
  void decreaseReactionCount(String id, Instant now);
}
