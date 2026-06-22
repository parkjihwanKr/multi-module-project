package com.memecommerce.user.app.auth;

import com.memecommerce.session.port.export.SessionCommandOutboundPortV1;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.usecase.command.CreateSessionCommand;
import com.memecommerce.session.port.usecase.command.DeleteSessionCommand;
import com.memecommerce.session.port.usecase.command.UpsertSessionCommand;
import com.memecommerce.session.port.usecase.query.GetSessionQuery;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.auth.contract.app.AuthApplicationServiceV1;
import com.memecommerce.user.auth.export.service.AuthServiceV1;
import com.memecommerce.user.port.auth.usecase.common.AuthProcessStatus;
import com.memecommerce.user.auth.contract.usecase.request.AuthCallbackRequest;
import com.memecommerce.user.auth.export.usecase.request.LogoutRequest;
import com.memecommerce.user.auth.contract.usecase.request.PostConfirmRequest;
import com.memecommerce.user.auth.export.usecase.request.RefreshTokenRequest;
import com.memecommerce.user.auth.contract.usecase.response.AuthCallbackResponse;
import com.memecommerce.user.auth.contract.usecase.response.LogoutResponse;
import com.memecommerce.user.auth.contract.usecase.response.RefreshResponse;
import com.memecommerce.user.auth.contract.usecase.response.TouchLastLoginUserResponse;
import com.memecommerce.user.port.auth.usecase.result.AuthCallbackExchangeResult;
import com.memecommerce.user.port.auth.usecase.result.LogoutResult;
import com.memecommerce.user.port.auth.usecase.result.RefreshTokenResult;
import com.memecommerce.user.auth.export.identity.IdentityParser;
import com.memecommerce.user.export.service.UserServiceV1;
import com.memecommerce.user.export.usecase.command.PostConfirmUserCommand;
import com.memecommerce.user.port.auth.usecase.exception.AuthCallbackForbiddenException;
import com.memecommerce.user.port.auth.usecase.exception.LogoutForbiddenException;
import com.memecommerce.user.port.auth.usecase.exception.RefreshForbiddenException;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AuthApplicationServiceImplV1 implements AuthApplicationServiceV1 {

  // 테스트
  private final AuthServiceV1 authService;
  private final UserServiceV1 userService;
  private final IdentityParser identityParser;
  private final SessionQueryOutboundPortV1 sessionQueryOutboundPort;
  private final SessionCommandOutboundPortV1 sessionCommandOutboundPort;

  @Override
  public void postConfirm(PostConfirmRequest request) {
    String providerName = identityParser.extractProviderNameOrNull(request.getIdentitiesJson());
    userService.postConfirm(PostConfirmUserCommand.from(request, providerName));
  }

  @Override
  public AuthCallbackResponse callbackHostUi(AuthCallbackRequest request) {
    AuthCallbackExchangeResult result = authService.callbackHostedUi(request);
    validateCallbackResult(result);

    SessionSnapshot sessionSnapshot =
        sessionCommandOutboundPort.save(
            CreateSessionCommand.of(
                result.getSub(),
                result.getRefreshToken(),
                result.getRefreshTtlSec()));

    return AuthCallbackResponse.of(
        sessionSnapshot.getSessionId(),
        result.getRedirectUrl(),
        result.getRefreshTtlSec(),
        result.getCookieDomain());
  }

  @Override
  public LogoutResponse logout(String sessionId) {
    final String sessionType = AuthConstants.WEB_PREFIX;
    SessionSnapshot sessionSnapshot =
        sessionQueryOutboundPort.findById(GetSessionQuery.of(sessionId, sessionType));

    LogoutResult result =
        authService.logout(LogoutRequest.of(sessionId, sessionSnapshot.getRefreshToken()));
    validateLogoutResult(result);

    sessionCommandOutboundPort.delete(
        DeleteSessionCommand.of(sessionSnapshot.getUserSub(), sessionType));

    return LogoutResponse.of(result.getCookieDomain());
  }

  @Override
  public RefreshResponse refresh(String sessionId) {
    final String sessionType = AuthConstants.WEB_PREFIX;
    SessionSnapshot sessionSnapshot =
        sessionQueryOutboundPort.findById(GetSessionQuery.of(sessionId, sessionType));

    RefreshTokenResult result =
        authService.refresh(
            RefreshTokenRequest.of(
                sessionId,
                sessionType,
                sessionSnapshot.getRefreshToken()));
    validateRefreshResult(result);

    String newTokenSub = identityParser.extractSub(result.getIdToken());
    if (!sessionSnapshot.getUserSub().equals(newTokenSub)) {
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
    }

    User user = userService.findBySub(newTokenSub);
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

  @Override
  public TouchLastLoginUserResponse touchLastLogin(String sub) {
    User user = userService.touchLastLogin(sub);
    return TouchLastLoginUserResponse.from(user);
  }

  private static void validateCallbackResult(AuthCallbackExchangeResult result) {
    if (result.getStatus() == AuthProcessStatus.INVALID_REQUEST) {
      throw new IllegalArgumentException(result.getMessage());
    }
    if (result.getStatus() == AuthProcessStatus.REJECTED) {
      throw new AuthCallbackForbiddenException(result.getMessage());
    }
    if (result.getStatus() == AuthProcessStatus.FAILED) {
      throw new IllegalStateException(result.getMessage());
    }
  }

  private static void validateLogoutResult(LogoutResult result) {
    if (result.getStatus() == AuthProcessStatus.INVALID_REQUEST) {
      throw new IllegalArgumentException(result.getMessage());
    }
    if (result.getStatus() == AuthProcessStatus.REJECTED) {
      throw new LogoutForbiddenException(result.getMessage());
    }
    if (result.getStatus() == AuthProcessStatus.FAILED) {
      throw new IllegalStateException(result.getMessage());
    }
  }

  private static void validateRefreshResult(RefreshTokenResult result) {
    if (result.getStatus() == AuthProcessStatus.INVALID_REQUEST) {
      throw new IllegalArgumentException(result.getMessage());
    }
    if (result.getStatus() == AuthProcessStatus.REJECTED) {
      throw new RefreshForbiddenException(result.getMessage());
    }
    if (result.getStatus() == AuthProcessStatus.FAILED) {
      throw new IllegalStateException(result.getMessage());
    }
  }
}
