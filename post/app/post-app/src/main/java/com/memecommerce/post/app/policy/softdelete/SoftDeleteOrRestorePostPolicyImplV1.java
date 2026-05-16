package com.memecommerce.post.app.policy.softdelete;

import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import java.time.Instant;

public class SoftDeleteOrRestorePostPolicyImplV1 implements SoftDeleteOrRestorePostPolicy{

  @Override
  public void validateSoftDeleteOrRestore(
      PostAccessLevel accessLevel, String role, boolean isFlags, Instant deletedAt) {
    // 1) 삭제를 할 수 있는 권한 검증
    PostAccessLevel.canAccess(accessLevel, role);

    // 2) 삭제된 기록은 없지만, 복구를 요청할 때
    if (deletedAt == null && !isFlags)
      throw new PostCustomException(PostExceptionCode.CAN_NOT_RESTORE);

    // 3) 삭제된 기록이 있는데, 삭제를 요청할 때
    if (deletedAt != null && isFlags)
      throw new PostCustomException(PostExceptionCode.ALREADY_DELETE);
  }
}
