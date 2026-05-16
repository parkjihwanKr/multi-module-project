package com.memecommerce.comment.port.repository;

import com.memecommerce.comment.domain.entity.Comment;

public interface CommentAtomicRepositoryV1 {
  void create(Comment comment);
  void deleteById(String id);
}
