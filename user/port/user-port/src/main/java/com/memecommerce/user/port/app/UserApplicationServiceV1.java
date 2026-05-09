package com.memecommerce.user.port.app;

import com.memecommerce.user.port.usecase.general.request.PatchRoleRequest;
import com.memecommerce.user.port.usecase.general.request.PatchUserRequest;
import com.memecommerce.user.port.usecase.general.request.SoftDeleteOrRestoreRequest;
import com.memecommerce.user.port.usecase.general.response.GetUserResponse;
import com.memecommerce.user.port.usecase.general.response.PatchRoleResponse;
import com.memecommerce.user.port.usecase.general.response.PatchUserResponse;
import com.memecommerce.user.port.usecase.general.response.TouchLastLoginUserResponse;

public interface UserApplicationServiceV1 {
  GetUserResponse get(String sub);
  TouchLastLoginUserResponse touchLastLogin(String sub);
  PatchUserResponse patch(PatchUserRequest request);
  PatchRoleResponse patchRole(PatchRoleRequest request);
  void softDeleteOrRestore(SoftDeleteOrRestoreRequest request);
}
