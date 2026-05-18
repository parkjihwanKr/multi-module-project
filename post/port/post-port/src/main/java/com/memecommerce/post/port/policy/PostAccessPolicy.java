package com.memecommerce.post.port.policy;

import java.util.function.Function;

public final class PostAccessPolicy {

  private PostAccessPolicy() {}

  public enum Failure {
    SELLER_POST_USER_FORBIDDEN,
    ADMIN_POST_NON_ADMIN_FORBIDDEN,
    NOT_EXIST_ACCESS_LEVEL
  }

  public static void validateAccess(String accessLevel, String role) {
    validateAccess(accessLevel, role, failure -> new IllegalArgumentException(failure.name()));
  }

  public static void validateAccess(
      String accessLevel,
      String role,
      Function<Failure, ? extends RuntimeException> exceptionFactory) {
    Failure failure = PostAccessPolicyRules.findFailure(accessLevel, role);
    if (failure != null) {
      throw exceptionFactory.apply(failure);
    }
  }
}
