package com.memecommerce.post.app.policy;

import com.memecommerce.post.app.policy.create.CreatePostPolicy;
import com.memecommerce.post.app.policy.get.GetPostPolicy;
import com.memecommerce.post.app.policy.patch.PatchPostPolicy;
import com.memecommerce.post.app.policy.softdelete.SoftDeleteOrRestorePostPolicy;
import com.memecommerce.post.domain.entity.PostAccessLevel;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostPolicies {
  private final CreatePostPolicy create;
  private final GetPostPolicy get;
  private final SoftDeleteOrRestorePostPolicy softDeleteOrRestore;
  private final PatchPostPolicy patch;
  public PostAccessLevel validateCreate(
      String title, String content, String requestAccessLevel, String userAccessLevel) {
    return create.validateAndReturnAccessLevel(title, content, requestAccessLevel, userAccessLevel);
  }
  public void validateGet(PostAccessLevel accessLevel, String role) {
    get.validateGet(accessLevel, role);
  }
  public void validateSoftDeleteOrRestore(
      PostAccessLevel accessLevel, String role, boolean isFlags, Instant deletedAt) {
    softDeleteOrRestore.validateSoftDeleteOrRestore(
        accessLevel, role, isFlags, deletedAt);
  }
  public void validatePatch(
      PostAccessLevel beforeAccessLevel,
      String role,
      boolean owner,
      PostAccessLevel nextAccessLevel,
      Boolean pinned) {
    patch.validatePatch(beforeAccessLevel, role, owner, nextAccessLevel, pinned);
  }
}
