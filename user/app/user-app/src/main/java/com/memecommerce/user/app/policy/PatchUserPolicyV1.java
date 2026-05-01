package com.memecommerce.user.app.policy;

import com.memecommerce.user.app.plan.PatchUserPlan;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.port.usecase.general.request.PatchUserRequest;

public interface PatchUserPolicyV1 {
  PatchUserPlan plan(PatchUserRequest request, User before, boolean nicknameAvailable);
}
