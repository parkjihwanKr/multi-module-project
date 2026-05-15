package com.memecommerce.post.app.policy.get;

import com.memecommerce.post.domain.entity.PostAccessLevel;

public class GetPostPolicyImplV1 implements GetPostPolicy{

  @Override
  public void validateGet(PostAccessLevel accessLevel, String role) {
    PostAccessLevel.canCrud(accessLevel, role);
  }
}
