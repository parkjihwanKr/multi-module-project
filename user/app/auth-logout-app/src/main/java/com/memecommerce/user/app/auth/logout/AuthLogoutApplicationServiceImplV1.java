package com.memecommerce.user.app.auth.logout;

import com.memecommerce.session.port.export.SessionCommandOutboundPortV1;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.usecase.command.DeleteSessionCommand;
import com.memecommerce.session.port.usecase.query.GetSessionQuery;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;
import com.memecommerce.user.auth.contract.app.AuthLogoutApplicationServiceV1;
import com.memecommerce.user.auth.contract.usecase.response.LogoutResponse;
import com.memecommerce.user.port.auth.logout.service.AuthLogoutServiceV1;
import com.memecommerce.user.port.auth.logout.usecase.command.LogoutCommand;
import com.memecommerce.user.port.auth.logout.usecase.result.LogoutResult;
import com.memecommerce.user.port.auth.logout.usecase.status.AuthProcessStatus;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AuthLogoutApplicationServiceImplV1 implements AuthLogoutApplicationServiceV1 {
  private final AuthLogoutServiceV1 authLogoutService;
  private final SessionQueryOutboundPortV1 sessionQueryOutboundPort;
  private final SessionCommandOutboundPortV1 sessionCommandOutboundPort;

  @Override
  public LogoutResponse logout(String sessionId) {
    final String sessionType = "WEB_PREFIX";
    SessionSnapshot sessionSnapshot =
        sessionQueryOutboundPort.findById(GetSessionQuery.of(sessionId, sessionType));

    LogoutResult result =
        authLogoutService.logout(LogoutCommand.of(sessionId, sessionSnapshot.getRefreshToken()));
    validateLogoutResult(result);

    sessionCommandOutboundPort.delete(
        DeleteSessionCommand.of(sessionSnapshot.getUserSub(), sessionType));

    return LogoutResponse.of(result.getCookieDomain());
  }

  private static void validateLogoutResult(LogoutResult result) {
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
}
