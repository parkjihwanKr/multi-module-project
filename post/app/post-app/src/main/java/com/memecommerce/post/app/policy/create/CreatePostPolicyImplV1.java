package com.memecommerce.post.app.policy.create;

import com.memecommerce.post.app.policy.profanity.PostContentPolicy;
import com.memecommerce.post.domain.entity.PostAccessLevel;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreatePostPolicyImplV1 implements CreatePostPolicy {
  private final PostContentPolicy contentPolicy;

  @Override
  public PostAccessLevel validateAndReturnAccessLevel(
      String title, String content,
      String requestAccessLevel, String userAccessLevel) {
    // 1) title/content 비속터 필터 검증
    contentPolicy.validate(title, content);

    // 2) AccessLevel 검증
    PostAccessLevel targetAccessLevel = PostAccessLevel.from(requestAccessLevel);
    return PostAccessLevel.canCrud(targetAccessLevel, userAccessLevel);
  }
}
