package com.memecommerce.user.contract.app;

import com.memecommerce.user.contract.usecase.request.CheckNicknameRequest;
import com.memecommerce.user.contract.usecase.request.PatchRoleRequest;
import com.memecommerce.user.contract.usecase.request.PatchUserRequest;
import com.memecommerce.user.contract.usecase.request.SoftDeleteOrRestoreRequest;
import com.memecommerce.user.contract.usecase.response.CheckNicknameResponse;
import com.memecommerce.user.contract.usecase.response.GetUserResponse;
import com.memecommerce.user.contract.usecase.response.PatchRoleResponse;
import com.memecommerce.user.contract.usecase.response.PatchUserResponse;

public interface UserApplicationServiceV1 {
  GetUserResponse get(String sub);
  PatchUserResponse patch(PatchUserRequest request);
  PatchRoleResponse patchRole(PatchRoleRequest request);
  void softDeleteOrRestore(SoftDeleteOrRestoreRequest request);
  CheckNicknameResponse checkNickname(CheckNicknameRequest request);
}
