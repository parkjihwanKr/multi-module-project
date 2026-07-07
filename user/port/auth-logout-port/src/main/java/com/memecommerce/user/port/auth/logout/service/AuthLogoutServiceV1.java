package com.memecommerce.user.port.auth.logout.service;

import com.memecommerce.user.port.auth.logout.usecase.command.LogoutCommand;
import com.memecommerce.user.port.auth.logout.usecase.result.LogoutResult;

public interface AuthLogoutServiceV1 {
  LogoutResult logout(LogoutCommand command);
}
