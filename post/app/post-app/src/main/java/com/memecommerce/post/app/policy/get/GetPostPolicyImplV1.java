package com.memecommerce.post.app.policy.get;

import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.port.policy.PostAccessPolicy;

public class GetPostPolicyImplV1 implements GetPostPolicy{

  @Override
  public void validateGet(PostAccessLevel accessLevel, String role) {
    PostAccessPolicy.validateAccess(
        accessLevel == null ? null : accessLevel.getCode(), role, this::toPostException);
  }

  private PostCustomException toPostException(PostAccessPolicy.Failure failure) {
    return switch (failure) {
      case NOT_EXIST_ACCESS_LEVEL ->
          new PostCustomException(PostExceptionCode.NOT_EXIST_ACCESS_LEVEL);
      case SELLER_POST_USER_FORBIDDEN, ADMIN_POST_NON_ADMIN_FORBIDDEN ->
          new PostCustomException(PostExceptionCode.UNAUTHORIZED_CREATE_OR_UPDATE);
    };
  }
}
