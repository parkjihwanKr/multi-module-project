package com.memecommerce.post.app.policy.create;

import com.memecommerce.post.domain.entity.PostAccessLevel;

public interface CreatePostPolicy {
  PostAccessLevel validateAndReturnAccessLevel(
      String title, String content,
      String requestAccessLevel, String userAccessLevel);
}
