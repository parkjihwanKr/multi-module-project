package com.memecommerce.user.port.app;

import com.memecommerce.user.port.usecase.general.command.PatchRoleCommand;
import com.memecommerce.user.port.usecase.general.result.PatchRoleResult;

public interface UserApplicationServiceV1 {
  PatchRoleResult requestPatchRoleAndReturn(PatchRoleCommand command);
}
