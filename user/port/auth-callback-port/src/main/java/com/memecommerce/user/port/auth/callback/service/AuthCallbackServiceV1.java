package com.memecommerce.user.port.auth.callback.service;

import com.memecommerce.user.port.auth.callback.usecase.command.AuthCallbackCommand;
import com.memecommerce.user.port.auth.callback.usecase.result.AuthCallbackExchangeResult;
import com.memecommerce.user.domain.entity.User;

public interface AuthCallbackServiceV1 {
  User ensureUserExists(AuthCallbackExchangeResult result);
  AuthCallbackExchangeResult callbackHostedUi(AuthCallbackCommand command);
}
