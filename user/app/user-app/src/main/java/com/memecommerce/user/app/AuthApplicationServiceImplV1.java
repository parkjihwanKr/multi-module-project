package com.memecommerce.user.app;

import com.memecommerce.common.domain.exception.DomainException;
import com.memecommerce.session.port.export.SessionCommandOutboundPortV1;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.usecase.command.CreateSessionCommand;
import com.memecommerce.session.port.usecase.command.DeleteSessionCommand;
import com.memecommerce.session.port.usecase.command.UpsertSessionCommand;
import com.memecommerce.session.port.usecase.query.GetSessionQuery;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;
import com.memecommerce.user.app.constants.AuthConstants;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.port.app.AuthApplicationServiceV1;
import com.memecommerce.user.port.identity.IdentityParser;
import com.memecommerce.user.port.service.AuthServiceV1;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.port.usecase.general.command.PostConfirmUserCommand;
import com.memecommerce.user.port.usecase.general.common.AuthProcessStatus;
import com.memecommerce.user.port.usecase.general.exception.AuthCallbackForbiddenException;
import com.memecommerce.user.port.usecase.general.exception.LogoutForbiddenException;
import com.memecommerce.user.port.usecase.general.exception.RefreshForbiddenException;
import com.memecommerce.user.port.usecase.general.request.AuthCallbackRequest;
import com.memecommerce.user.port.usecase.general.request.LogoutRequest;
import com.memecommerce.user.port.usecase.general.request.PostConfirmRequest;
import com.memecommerce.user.port.usecase.general.request.RefreshRequest;
import com.memecommerce.user.port.usecase.general.request.RefreshTokenRequest;
import com.memecommerce.user.port.usecase.general.response.AuthCallbackResponse;
import com.memecommerce.user.port.usecase.general.response.LogoutResponse;
import com.memecommerce.user.port.usecase.general.response.RefreshResponse;
import com.memecommerce.user.port.usecase.general.result.AuthCallbackExchangeResult;
import com.memecommerce.user.port.usecase.general.result.LogoutResult;
import com.memecommerce.user.port.usecase.general.result.RefreshTokenResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class AuthApplicationServiceImplV1 implements AuthApplicationServiceV1 {

  private final AuthServiceV1 authService;
  private final UserServiceV1 userService;
  private final IdentityParser identityParser;
  private final SessionQueryOutboundPortV1 sessionQueryOutboundPort;
  private final SessionCommandOutboundPortV1 sessionCommandOutboundPort;

  @Override
  public void postConfirm(PostConfirmRequest request) {
    // 1) 사용자 존재하는지
    try {
      userService.findBySub(request.getSub());
      return;
    } catch (UserCustomException e) {
      if (!isUserException(e, UserExceptionCode.NOT_FOUND)) {
        throw e;
      }
    }

    // 2) identity payload에서 provider 추출
    String providerName = identityParser.extractProviderNameOrNull(request.getIdentitiesJson());
    if (!PostConfirmUserCommand.supports(providerName)) return;

    PostConfirmUserCommand command = PostConfirmUserCommand.from(request, providerName);

    // 3) 최초 사용자 생성
    try {
      userService.postConfirm(command);
    } catch (UserCustomException e) {
      if (isUserException(e, UserExceptionCode.CONFLICT)) return;
      throw e;
    }
  }

  @Override
  public AuthCallbackResponse callbackHostUi(AuthCallbackRequest request) {
    // 1) Cognito 콜백 교환 요청
    AuthCallbackExchangeResult ex = authService.callbackHostedUi(request);

    // 2) 애플리케이션 오류 처리
    if (AuthProcessStatus.INVALID_REQUEST.equals(ex.getStatus())) {
      throw new IllegalArgumentException(ex.getMessage());
    }
    if (AuthProcessStatus.REJECTED.equals(ex.getStatus())) {
      throw new AuthCallbackForbiddenException(ex.getMessage());
    }
    if (AuthProcessStatus.FAILED.equals(ex.getStatus())) {
      throw new IllegalStateException(ex.getMessage());
    }

    // 3) 콜백으로 받은 sub가 우리 서비스의 활성 사용자와 연결되는지 확인
    User user = findActiveUserOrThrow(ex.getSub());

    // 4) 세션 생성
    CreateSessionCommand command =
        CreateSessionCommand.of(user.getSub(), ex.getRefreshToken(), ex.getRefreshTtlSec());
    SessionSnapshot sessionSnapshot = sessionCommandOutboundPort.save(command);

    // 5) 콜백 성공 데이터 반환
    return AuthCallbackResponse.of(
        sessionSnapshot.getSessionId(),
        ex.getRedirectUrl(),
        ex.getRefreshTtlSec(),
        ex.getCookieDomain());
  }

  @Override
  public LogoutResponse logout(String sessionId) {
    // 1) 세션 조회
    final String sessionType = AuthConstants.WEB_PREFIX;
    SessionSnapshot sessionSnapshot = findLogoutSessionOrThrow(sessionId, sessionType);

    // 2) 로컬 세션 삭제
    sessionCommandOutboundPort.delete(
        DeleteSessionCommand.of(sessionSnapshot.getUserSub(), sessionType));

    // 3) Cognito revoke는 외부 인증 서버 정리이므로 로컬 로그아웃을 막지 않음
    LogoutResult result =
        authService.logout(LogoutRequest.of(sessionId, sessionSnapshot.getRefreshToken()));
    if (!AuthProcessStatus.SUCCESS.equals(result.getStatus())) {
      log.warn("Cognito logout skipped. status={}, message={}",
          result.getStatus(), result.getMessage());
    }

    // 4) 쿠키 생성을 위한 로그아웃 결과 반환
    return LogoutResponse.of(result.getCookieDomain());
  }

  @Override
  public RefreshResponse refresh(RefreshRequest request) {
    // 1) 세션 조회
    final String sessionId = request.getSessionId();
    final String sessionType = AuthConstants.WEB_PREFIX;
    SessionSnapshot sessionSnapshot = findRefreshSessionOrThrow(sessionId, sessionType);

    // 2) Cognito 갱신 요청
    RefreshTokenResult result =
        authService.refresh(
            RefreshTokenRequest.of(
                sessionId, sessionType, sessionSnapshot.getRefreshToken()));

    // 3) id token에서 sub 추출
    if (AuthProcessStatus.INVALID_REQUEST.equals(result.getStatus())) {
      throw new IllegalArgumentException(result.getMessage());
    }
    if (AuthProcessStatus.REJECTED.equals(result.getStatus())) {
      throw new RefreshForbiddenException(result.getMessage());
    }
    if (AuthProcessStatus.FAILED.equals(result.getStatus())) {
      throw new IllegalStateException(result.getMessage());
    }

    String newTokenOfSub = identityParser.extractSub(result.getIdToken());

    // 4) 세션 소유자 검증
    if (!sessionSnapshot.getUserSub().equals(newTokenOfSub)) {
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
    }

    // 5) 사용자 조회
    User user = findRefreshUserOrThrow(newTokenOfSub);

    // 6) 세션 갱신
    SessionSnapshot newSessionSnapshot =
        sessionCommandOutboundPort.upsert(
            UpsertSessionCommand.of(
                sessionSnapshot.getSessionId(),
                sessionType,
                user.getSub(),
                result.getRefreshToken(),
                result.getRefreshTtl()));

    // 7) 쿠키 생성을 위한 세션 결과 반환
    int refreshTtlSec = Math.toIntExact(result.getRefreshTtl());
    // 8) 응답 반환
    return RefreshResponse.of(
        "session refreshed",
        newSessionSnapshot.getSessionId(),
        refreshTtlSec,
        result.getCookieDomain());
  }

  private SessionSnapshot findLogoutSessionOrThrow(String sessionId, String sessionType) {
    try {
      return sessionQueryOutboundPort.findById(GetSessionQuery.of(sessionId, sessionType));
    } catch (DomainException e) {
      if (e.getStatus() == 400 || e.getStatus() == 404) {
        throw new LogoutForbiddenException("session is not valid");
      }
      throw e;
    }
  }

  private SessionSnapshot findRefreshSessionOrThrow(String sessionId, String sessionType) {
    try {
      return sessionQueryOutboundPort.findById(GetSessionQuery.of(sessionId, sessionType));
    } catch (DomainException e) {
      if (e.getStatus() == 400 || e.getStatus() == 404) {
        throw new RefreshForbiddenException("session is not valid");
      }
      throw e;
    }
  }

  private User findActiveUserOrThrow(String sub) {
    try {
      User user = userService.findBySub(sub);
      if (user.isDeleted()) {
        throw new AuthCallbackForbiddenException("user is deleted");
      }
      return user;
    } catch (UserCustomException e) {
      if (isUserException(e, UserExceptionCode.NOT_FOUND)) {
        throw new AuthCallbackForbiddenException("user is not registered");
      }
      throw e;
    }
  }

  private User findRefreshUserOrThrow(String sub) {
    try {
      User user = userService.findBySub(sub);
      if (user.isDeleted()) {
        throw new RefreshForbiddenException("user is deleted");
      }
      return user;
    } catch (UserCustomException e) {
      if (isUserException(e, UserExceptionCode.NOT_FOUND)) {
        throw new RefreshForbiddenException("user is not registered");
      }
      throw e;
    }
  }

  private boolean isUserException(UserCustomException e, UserExceptionCode code) {
    return e != null && e.getCode() == code;
  }
}
