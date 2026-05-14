package com.memecommerce.post.port.service;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.port.usecase.command.CreatePostCommand;

public interface PostCommandServiceV1 {
  Post create(CreatePostCommand command);
}
