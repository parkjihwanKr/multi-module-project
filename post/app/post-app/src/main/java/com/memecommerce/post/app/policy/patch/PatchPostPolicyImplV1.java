package com.memecommerce.post.app.policy.patch;

import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import java.util.Locale;

public class PatchPostPolicyImplV1 implements PatchPostPolicy{

  @Override
  public void validatePatch(
      PostAccessLevel beforeAccessLevel,
      String role,
      boolean owner,
      PostAccessLevel nextAccessLevel,
      Boolean pinned) {
    if (!owner && !"ADMIN".equals(normalizeRole(role))) {
      throw new PostCustomException(PostExceptionCode.UNAUTHORIZED_CREATE_OR_UPDATE);
    }

    PostAccessLevel.canAccess(beforeAccessLevel, role);

    if (nextAccessLevel != null) {
      PostAccessLevel.canCrud(nextAccessLevel, role);
    }

    if (Boolean.TRUE.equals(pinned) && !"ADMIN".equals(normalizeRole(role))) {
      throw new PostCustomException(PostExceptionCode.UNAUTHORIZED_CREATE_OR_UPDATE);
    }
  }

  private static String normalizeRole(String role) {
    if (role == null || role.isBlank()) return null;
    String normalized = role.trim().toUpperCase(Locale.ROOT);
    return normalized.startsWith("ROLE_")
        ? normalized.substring("ROLE_".length())
        : normalized;
  }
}
