package com.memecommerce.post.app.policy.create;

import com.memecommerce.post.app.policy.profanity.PostContentPolicy;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreatePostPolicyImplV1 implements CreatePostPolicy {
  private final PostContentPolicy contentPolicy;

  @Override
  public void validate(String title, String content) {
    // 1) title/content 비속터 필터 검증
    contentPolicy.validate(title, content);
  }
}
