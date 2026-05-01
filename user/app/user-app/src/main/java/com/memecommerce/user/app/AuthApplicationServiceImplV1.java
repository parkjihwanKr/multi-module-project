package com.memecommerce.user.app;

import com.memecommerce.common.web.jwt.CookieUtils;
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
import com.memecommerce.user.port.usecase.general.common.Outcome;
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
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AuthApplicationServiceImplV1 implements AuthApplicationServiceV1 {

  private final AuthServiceV1 authService;
  private final UserServiceV1 userService;
  private final IdentityParser identityParser;
  private final SessionQueryOutboundPortV1 sessionOutboundPort;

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
    PostConfirmUserCommand command = PostConfirmUserCommand.from(request, providerName);

    // 3) 최초 사용자 생성
    try {
      userService.postConfirm(command);
    } catch (UserCustomException e) {
      if (isUserException(e, UserExceptionCode.CONFLICT)) {
        return;
      }
      throw e;
    }
  }

  @Override
  public AuthCallbackResponse callbackHostUi(AuthCallbackRequest request) {
    // 1) Cognito 콜백 교환 요청
    AuthCallbackExchangeResult ex = authService.callbackHostedUi(request);

    // 2) 애플리케이션 오류 처리
    if (ex.getOutcome().equals(Outcome.BAD_REQUEST)) {
      throw new IllegalArgumentException(ex.getMessage());
    }
    if (ex.getOutcome().equals(Outcome.FORBIDDEN)) {
      throw new AuthCallbackForbiddenException(ex.getMessage());
    }

    // 3) 세션 생성
    CreateSessionCommand command =
        CreateSessionCommand.of(ex.getSub(), ex.getRefreshToken(), ex.getRefreshTtlSec());
    SessionSnapshot sessionSnapshot = sessionOutboundPort.save(command);

    // 4) 콜백 성공 데이터 반환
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
    SessionSnapshot sessionSnapshot =
        sessionOutboundPort.findById(GetSessionQuery.of(sessionId, sessionType));

    // 2) Cognito 로그아웃 요청
    LogoutResult result =
        authService.logout(LogoutRequest.of(sessionId, sessionSnapshot.getRefreshToken()));

    if (Outcome.BAD_REQUEST.equals(result.getOutcome())) {
      throw new IllegalArgumentException(result.getMessage());
    }
    if (Outcome.FORBIDDEN.equals(result.getOutcome())) {
      throw new LogoutForbiddenException(result.getMessage());
    }

    // 3) 로컬 세션 삭제
    sessionOutboundPort.delete(
        DeleteSessionCommand.of(sessionSnapshot.getUserSub(), sessionType));

    // 4) 세션 쿠키 만료 처리
    String deleteCookie =
        CookieUtils.buildCookie(AuthConstants.SESSION_ID, "", 0, result.getCookieDomain(), true);

    // 5) 응답 반환
    Map<String, String> headers = getSuccessHeader();
    return LogoutResponse.success(
        Outcome.NO_CONTENT, "logout completed", headers, List.of(deleteCookie));
  }

  @Override
  public RefreshResponse refresh(RefreshRequest request) {
    // 1) 세션 조회
    final String sessionId = request.getSessionId();
    final String sessionType = AuthConstants.WEB_PREFIX;
    SessionSnapshot sessionSnapshot =
        sessionOutboundPort.findById(GetSessionQuery.of(sessionId, sessionType));

    // 2) Cognito 갱신 요청
    RefreshTokenResult result =
        authService.refresh(
            RefreshTokenRequest.of(
                sessionId, sessionType, sessionSnapshot.getRefreshToken()));

    // 3) id token에서 sub 추출
    if (Outcome.BAD_REQUEST.getCode().equals(result.getOutcome())) {
      throw new IllegalArgumentException(result.getMessage());
    }
    if (Outcome.FORBIDDEN.getCode().equals(result.getOutcome())) {
      throw new RefreshForbiddenException(result.getMessage());
    }

    String newTokenOfSub = identityParser.extractSub(result.getIdToken());

    // 4) 세션 소유자 검증
    if (!sessionSnapshot.getUserSub().equals(newTokenOfSub)) {
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
    }

    // 5) 사용자 조회
    User user = userService.findBySub(newTokenOfSub);

    // 6) 세션 갱신
    SessionSnapshot newSessionSnapshot =
        sessionOutboundPort.upsert(
            UpsertSessionCommand.of(
                sessionSnapshot.getSessionId(),
                sessionType,
                user.getSub(),
                result.getRefreshToken(),
                result.getRefreshTtl()));

    // 7) 세션 쿠키 재생성
    int refreshTtlSec = (int) newSessionSnapshot.getRefreshTtl();
    String setCookie =
        CookieUtils.buildCookie(
            AuthConstants.SESSION_ID,
            newSessionSnapshot.getSessionId(),
            refreshTtlSec,
            result.getCookieDomain(),
            true);

    // 8) 응답 반환
    Map<String, String> headers = getSuccessHeader();
    return RefreshResponse.success(
        Outcome.OK,
        "session refreshed",
        headers,
        List.of(setCookie),
        newSessionSnapshot.getSessionId());
  }

  private Map<String, String> getSuccessHeader() {
    return Map.of(
        "Pragma", "no-cache",
        "Cache-Control", "no-store");
  }

  private boolean isUserException(UserCustomException e, UserExceptionCode code) {
    return e != null && e.getCode() == code;
  }
}
