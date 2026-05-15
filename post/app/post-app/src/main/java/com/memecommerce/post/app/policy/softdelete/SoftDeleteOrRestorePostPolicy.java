package com.memecommerce.post.app.policy.softdelete;

import com.memecommerce.post.domain.entity.PostAccessLevel;
import java.time.Instant;

public interface SoftDeleteOrRestorePostPolicy {
  void validateSoftDeleteOrRestore(
      PostAccessLevel accessLevel, String role,
      boolean isFlags, Instant deletedAt);
}
