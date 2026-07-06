package com.memecommerce.post.port.export.policy;

import com.memecommerce.post.domain.entity.PostAccessLevel;
import java.util.Locale;

final class PostAccessPolicyRules {

  private PostAccessPolicyRules() {}

  static PostAccessPolicy.Failure findFailure(String accessLevel, String role) {
    return findFailure(parseAccessLevel(accessLevel), role);
  }

  private static PostAccessLevel parseAccessLevel(String accessLevel) {
    if (accessLevel == null || accessLevel.isBlank()) return null;

    String normalizedAccessLevel = accessLevel.trim().toUpperCase(Locale.ROOT);
    for (PostAccessLevel candidate : PostAccessLevel.values()) {
      if (candidate.getCode().equals(normalizedAccessLevel)) {
        return candidate;
      }
    }
    return null;
  }

  private static PostAccessPolicy.Failure findFailure(PostAccessLevel accessLevel, String role) {
    if (accessLevel == null) return PostAccessPolicy.Failure.NOT_EXIST_ACCESS_LEVEL;

    return switch (accessLevel) {
      case PUBLIC, USER -> null;
      case SELLER -> "USER".equals(role) || role == null
          ? PostAccessPolicy.Failure.SELLER_POST_USER_FORBIDDEN
          : null;
      case ADMIN -> "ADMIN".equals(role)
          ? null
          : PostAccessPolicy.Failure.ADMIN_POST_NON_ADMIN_FORBIDDEN;
    };
  }
}
