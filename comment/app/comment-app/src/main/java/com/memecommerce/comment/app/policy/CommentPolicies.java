package com.memecommerce.comment.app.policy;

import com.memecommerce.comment.app.policy.create.CreateCommentPolicy;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommentPolicies {
  private final CreateCommentPolicy create;

  public void validateCreate(String accessLevel, String role, String content){
    create.validate(accessLevel, role, content);
  }
}
