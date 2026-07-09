package com.memecommerce.user.port.auth.callback.service;

import com.memecommerce.user.port.auth.callback.usecase.command.AuthCallbackCommand;
import com.memecommerce.user.port.auth.callback.usecase.result.AuthCallbackExchangeResult;

public interface AuthCallbackServiceV1 {
  void ensureUserExists(AuthCallbackExchangeResult result);
  AuthCallbackExchangeResult callbackHostedUi(AuthCallbackCommand command);
}
