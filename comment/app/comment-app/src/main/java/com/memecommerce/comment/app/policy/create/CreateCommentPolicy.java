package com.memecommerce.comment.app.policy.create;

public interface CreateCommentPolicy {
  void validate(String accessLevel, String role, String content);
}
