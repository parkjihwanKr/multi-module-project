package com.memecommerce.post.app.policy;

import com.memecommerce.post.app.policy.create.CreatePostPolicy;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostPolicies {
  private final CreatePostPolicy createPostPolicy;

  public void validateCreate(String title, String content) {
    createPostPolicy.validate(title, content);
  }
}
