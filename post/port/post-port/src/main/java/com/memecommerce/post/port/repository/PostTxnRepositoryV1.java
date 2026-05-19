package com.memecommerce.post.port.repository;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.port.usecase.command.PatchPostCommand;
import com.memecommerce.post.port.usecase.command.SoftDeleteOrRestoreCommand;
import java.time.Instant;

public interface PostTxnRepositoryV1 {
  void create(Post post);
  void softDelete(SoftDeleteOrRestoreCommand command, Instant now);
  void restore(SoftDeleteOrRestoreCommand command, Instant now);
  Post patch(PatchPostCommand command, Instant now);
  void increaseCommentCount(String postId);
  void decreaseCommentCount(String postId);
  void increaseReactionCount(String postId);
  void decreaseReactionCount(String postId);
}
