package com.memecommerce.post.port.repository;

import com.memecommerce.post.domain.entity.Post;

public interface PostAtomicRepositoryV1 {
  void create(Post post);

}
