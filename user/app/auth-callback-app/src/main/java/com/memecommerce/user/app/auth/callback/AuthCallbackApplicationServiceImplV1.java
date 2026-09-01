package com.memecommerce.user.app.auth.callback;

import com.memecommerce.session.port.export.SessionCommandOutboundPortV1;
import com.memecommerce.session.port.usecase.command.UpsertSessionCommand;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;
import com.memecommerce.user.auth.contract.app.AuthCallbackApplicationServiceV1;
import com.memecommerce.user.auth.contract.usecase.request.AuthCallbackRequest;
import com.memecommerce.user.auth.contract.usecase.response.AuthCallbackResponse;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.port.auth.callback.service.AuthCallbackServiceV1;
import com.memecommerce.user.port.auth.callback.usecase.command.AuthCallbackCommand;
import com.memecommerce.user.port.auth.callback.usecase.result.AuthCallbackExchangeResult;
import com.memecommerce.user.port.auth.callback.usecase.status.AuthProcessStatus;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AuthCallbackApplicationServiceImplV1 implements AuthCallbackApplicationServiceV1 {
  private static final Logger LOG = Logger.getLogger(AuthCallbackApplicationServiceImplV1.class.getName());

  private final AuthCallbackServiceV1 authService;
  private final SessionCommandOutboundPortV1 sessionCommandOutboundPort;
  
  @Override
  public AuthCallbackResponse callbackHostUi(AuthCallbackRequest request) {
    long callbackStartedAt = System.nanoTime();
    try {
      AuthCallbackCommand command = AuthCallbackCommand.of(
          request.getQueryParams(), request.getFunctionVersion(), request.getStartNano());
      AuthCallbackExchangeResult result = authService.callbackHostedUi(command);
      validateCallbackResult(result);

      long userStartedAt = System.nanoTime();
      User user;
      try {
        user = requireUserExists(result);
      } finally {
        logElapsed("ensure-user-exists", userStartedAt);
      }

      long sessionStartedAt = System.nanoTime();
      SessionSnapshot sessionSnapshot;
      try {
        sessionSnapshot =
            sessionCommandOutboundPort.upsert(
                UpsertSessionCommand.web(
                    user.getSub(),
                    result.getRefreshToken(),
                    user.getRole().getAuthority(),
                    user.getPubId(),
                    user.getNickname(),
                    result.getRefreshTtlSec()));
      } finally {
        logElapsed("session-upsert-total", sessionStartedAt);
      }

      return AuthCallbackResponse.of(
          sessionSnapshot.getSessionId(),
          result.getRedirectUrl(),
          result.getRefreshTtlSec(),
          result.getCookieDomain());
    } finally {
      logElapsed("auth-callback-total", callbackStartedAt);
    }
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
  
  private User requireUserExists(AuthCallbackExchangeResult result) {
    return authService.ensureUserExists(result);
  }

  private static void logElapsed(String step, long startedAt) {
    LOG.info(
        () ->
            "AuthCallback elapsed. step="
                + step
                + ", elapsedMs="
                + TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt));
  }
}
