package com.memecommerce.user.port.service;

import com.memecommerce.user.port.usecase.command.PatchRoleCommand;
import com.memecommerce.user.port.usecase.result.PatchRoleResult;

public interface UserApplicationServiceV1 {
  PatchRoleResult patchRoleAndReturn(PatchRoleCommand command);
}
