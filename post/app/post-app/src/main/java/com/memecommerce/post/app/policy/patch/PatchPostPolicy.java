package com.memecommerce.post.app.policy.patch;

import com.memecommerce.post.domain.entity.PostAccessLevel;

public interface PatchPostPolicy {
  void validatePatch(
      PostAccessLevel beforeAccessLevel,
      String role,
      boolean owner,
      PostAccessLevel nextAccessLevel,
      Boolean pinned);
}
