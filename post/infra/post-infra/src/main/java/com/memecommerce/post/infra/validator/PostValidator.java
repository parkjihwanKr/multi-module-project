package com.memecommerce.post.infra.validator;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;

public class PostValidator {
  public void validCreate(Post post) {
    if (post == null) {
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
    }
    requireNonBlank(post.getId());
    requireNonBlank(post.getUserSub());
    requireNonBlank(post.getTitle());
    requireNonBlank(post.getContent());
    requireNonBlank(post.getType());
    requireNonBlank(post.getStatus());
    if (post.getCreatedAt() == null || post.getUpdatedAt() == null) {
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
    }
  }

  private static void requireNonBlank(String value) {
    if (value == null || value.isBlank()) {
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
    }
  }
}
