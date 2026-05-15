package com.memecommerce.post.app.policy.get;

import com.memecommerce.post.domain.entity.PostAccessLevel;

public interface GetPostPolicy {
  void validateGet(PostAccessLevel accessLevel, String role);
}
