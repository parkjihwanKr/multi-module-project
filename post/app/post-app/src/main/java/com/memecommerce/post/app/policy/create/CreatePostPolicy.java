package com.memecommerce.post.app.policy.create;

public interface CreatePostPolicy {
  void validate(String title, String content);
}
