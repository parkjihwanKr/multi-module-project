package com.memecommerce.user.app.auth.callback;

import com.memecommerce.session.port.export.SessionCommandOutboundPortV1;
import com.memecommerce.session.port.usecase.command.UpsertSessionCommand;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;
import com.memecommerce.user.auth.contract.app.AuthCallbackApplicationServiceV1;
import com.memecommerce.user.auth.contract.usecase.request.AuthCallbackRequest;
import com.memecommerce.user.auth.contract.usecase.response.AuthCallbackResponse;
import com.memecommerce.user.port.auth.callback.service.AuthCallbackServiceV1;
import com.memecommerce.user.port.auth.callback.usecase.command.AuthCallbackCommand;
import com.memecommerce.user.port.auth.callback.usecase.result.AuthCallbackExchangeResult;
import com.memecommerce.user.port.auth.callback.usecase.status.AuthProcessStatus;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AuthCallbackApplicationServiceImplV1 implements AuthCallbackApplicationServiceV1 {
  private final AuthCallbackServiceV1 authService;
  private final SessionCommandOutboundPortV1 sessionCommandOutboundPort;
  
  @Override
  public AuthCallbackResponse callbackHostUi(AuthCallbackRequest request) {
    AuthCallbackCommand command = AuthCallbackCommand.of(
        request.getQueryParams(), request.getFunctionVersion(), request.getStartNano());
    AuthCallbackExchangeResult result = authService.callbackHostedUi(command);
    validateCallbackResult(result);
    requireUserExists(result);

    SessionSnapshot sessionSnapshot =
        sessionCommandOutboundPort.upsert(
            UpsertSessionCommand.web(
                result.getSub(),
                result.getRefreshToken(),
                result.getRefreshTtlSec()));

    return AuthCallbackResponse.of(
        sessionSnapshot.getSessionId(),
        result.getRedirectUrl(),
        result.getRefreshTtlSec(),
        result.getCookieDomain());
  }

  private static void validateCallbackResult(AuthCallbackExchangeResult result) {
    if (result.getStatus() == AuthProcessStatus.INVALID_REQUEST) {
      throw new IllegalArgumentException(result.getMessage());
    }
    if (result.getStatus() == AuthProcessStatus.REJECTED) {
      throw new IllegalArgumentException(result.getMessage());
    }
    if (result.getStatus() == AuthProcessStatus.FAILED) {
      throw new IllegalStateException(result.getMessage());
    }
  }
  
  private void requireUserExists(AuthCallbackExchangeResult result) {
    authService.findBySub(result.getSub());
  }
}
