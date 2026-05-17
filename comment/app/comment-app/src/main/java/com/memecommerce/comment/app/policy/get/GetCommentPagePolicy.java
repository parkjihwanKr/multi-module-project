package com.memecommerce.comment.app.policy.get;

public interface GetCommentPagePolicy {
  void validate(String accessLevel, String role);
}
