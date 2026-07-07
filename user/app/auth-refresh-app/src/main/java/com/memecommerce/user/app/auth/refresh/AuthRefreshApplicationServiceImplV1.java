package com.memecommerce.user.app.auth.refresh;

import com.memecommerce.session.port.export.SessionCommandOutboundPortV1;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.usecase.command.UpsertSessionCommand;
import com.memecommerce.session.port.usecase.query.GetSessionQuery;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;
import com.memecommerce.user.auth.contract.app.AuthRefreshApplicationServiceV1;
import com.memecommerce.user.auth.contract.usecase.response.RefreshResponse;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.port.auth.refresh.service.AuthRefreshServiceV1;
import com.memecommerce.user.port.auth.refresh.usecase.command.RefreshTokenCommand;
import com.memecommerce.user.port.auth.refresh.usecase.result.RefreshTokenResult;
import com.memecommerce.user.port.auth.refresh.usecase.status.AuthProcessStatus;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AuthRefreshApplicationServiceImplV1 implements AuthRefreshApplicationServiceV1 {

  private final AuthRefreshServiceV1 authRefreshService;
  private final SessionQueryOutboundPortV1 sessionQueryOutboundPort;
  private final SessionCommandOutboundPortV1 sessionCommandOutboundPort;

  @Override
  public RefreshResponse refresh(String sessionId) {
    final String sessionType = "WEB_PREFIX";
    SessionSnapshot sessionSnapshot =
        sessionQueryOutboundPort.findById(GetSessionQuery.of(sessionId, sessionType));

    RefreshTokenResult result =
        authRefreshService.refresh(
            RefreshTokenCommand.of(
                sessionId,
                sessionType,
                sessionSnapshot.getRefreshToken()));
    validateRefreshResult(result);

    String newTokenSub = authRefreshService.extractSub(result.getIdToken());
    if (!sessionSnapshot.getUserSub().equals(newTokenSub)) {
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
    }

    User user = authRefreshService.findBySub(newTokenSub);
    SessionSnapshot newSessionSnapshot =
        sessionCommandOutboundPort.upsert(
            UpsertSessionCommand.of(
                sessionSnapshot.getSessionId(),
                sessionType,
                user.getSub(),
                result.getRefreshToken(),
                result.getRefreshTtl()));

    return RefreshResponse.of(
        "session refreshed",
        result.getAccessToken(),
        newSessionSnapshot.getSessionId(),
        (int) newSessionSnapshot.getRefreshTtl(),
        result.getCookieDomain());
  }

  private static void validateRefreshResult(RefreshTokenResult result) {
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
