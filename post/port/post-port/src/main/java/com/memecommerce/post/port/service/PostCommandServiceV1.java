package com.memecommerce.post.port.service;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.port.usecase.command.CreatePostCommand;
import com.memecommerce.post.port.usecase.command.PatchPostCommand;
import com.memecommerce.post.port.usecase.command.SoftDeleteOrRestoreCommand;

public interface PostCommandServiceV1 {
  Post create(CreatePostCommand command);
  void softDelete(SoftDeleteOrRestoreCommand command);
  void restore(SoftDeleteOrRestoreCommand command);
  Post patch(PatchPostCommand command);
}
