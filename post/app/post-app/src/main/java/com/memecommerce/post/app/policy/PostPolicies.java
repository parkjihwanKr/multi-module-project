package com.memecommerce.post.app.policy;

import com.memecommerce.post.app.policy.create.CreatePostPolicy;
import com.memecommerce.post.app.policy.get.GetPostPolicy;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostPolicies {
  private final CreatePostPolicy create;
  private final GetPostPolicy get;
  public void validateCreate(String title, String content) {
    create.validate(title, content);
  }
  public void validateGet() {

  }
}
