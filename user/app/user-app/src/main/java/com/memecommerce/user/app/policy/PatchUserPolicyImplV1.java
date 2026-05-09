package com.memecommerce.user.app.policy;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.user.app.plan.PatchUserPlan;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.port.usecase.general.command.PatchUserCommand;
import com.memecommerce.user.port.usecase.general.request.PatchUserRequest;

public class PatchUserPolicyImplV1 implements PatchUserPolicyV1 {

  @Override
  public PatchUserPlan plan(
      PatchUserRequest request,
      User before,
      boolean nicknameAvailable) {
    DomainAssert.requireNonNull("request", request);
    DomainAssert.requireNonNull("before", before);

    // 1) 기본 요청 검증
    DomainAssert.requireNonBlank("sub", request.getSub());

    // 2) 닉네임 변경 여부 확인
    boolean nicknameChanged = isNicknameChanged(before, request.getNickname());

    // 3) 닉네임 중복 검증
    if (nicknameChanged && !nicknameAvailable) {
      throw new UserCustomException(UserExceptionCode.DUPLICATE_NICKNAME);
    }

    // 4) 수정 계획 반환
    return PatchUserPlan.of(PatchUserCommand.from(request), nicknameChanged);
  }

  private boolean isNicknameChanged(User before, String nextNickname) {
    if (nextNickname == null || nextNickname.isBlank()) {
      return false;
    }
    String currentNickname = before.getNickname();
    return currentNickname == null || !currentNickname.equals(nextNickname);
  }
}
