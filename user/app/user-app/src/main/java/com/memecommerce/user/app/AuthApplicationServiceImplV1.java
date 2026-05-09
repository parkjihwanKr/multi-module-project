package com.memecommerce.user.app;

import com.memecommerce.common.web.jwt.CookieUtils;
import com.memecommerce.session.port.export.SessionCommandOutboundPortV1;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.usecase.command.CreateSessionCommand;
import com.memecommerce.session.port.usecase.command.DeleteSessionCommand;
import com.memecommerce.session.port.usecase.query.GetSessionQuery;
import com.memecommerce.session.port.usecase.command.UpsertSessionCommand;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;
import com.memecommerce.user.app.constants.AuthConstants;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.port.app.AuthApplicationServiceV1;
import com.memecommerce.user.port.identity.IdentityParser;
import com.memecommerce.user.port.service.AuthServiceV1;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.port.usecase.general.common.Outcome;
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
  private final SessionQueryOutboundPortV1 sessionQueryOutboundPort;
  private final SessionCommandOutboundPortV1 sessionCommandOutboundPort;

  @Override
  public void postConfirm(PostConfirmRequest request) {
    // 1) Request 안에서 필요한 필드 추출
    String providerName = identityParser.extractProviderNameOrNull(request.getIdentitiesJson());

    // 2) 추출한 필드를 통한 User 최초 저장
    userService.postConfirmAndReturn(request, providerName);
  }

  @Override
  public AuthCallbackResponse callbackHostUi(AuthCallbackRequest request) {
    // 1) cognito callback 요청
    AuthCallbackExchangeResult ex = authService.callbackHostedUi(request);

    // 2) 결과에 따른 HttpStatus 결과 반환
    if (ex.getOutcome().equals(Outcome.BAD_REQUEST))
      return AuthCallbackResponse.badRequest(ex.getMessage());
    if (ex.getOutcome().equals(Outcome.FORBIDDEN))
      return AuthCallbackResponse.forbidden(ex.getMessage());

    // 3) Session 저장 후, Set-Cookie : sessionId의 반환 결과를 추가
    CreateSessionCommand query = CreateSessionCommand.of(
        ex.getSub(), ex.getRefreshToken(), ex.getRefreshTtlSec());
    SessionSnapshot sessionSnapshot = sessionCommandOutboundPort.save(query);
    String sessionId = sessionSnapshot.getSessionId();

    // 4) 쿠키 설정
    String setCookie = CookieUtils.buildCookie(
        AuthConstants.SESSION_ID,
        sessionId,
        ex.getRefreshTtlSec(),
        ex.getCookieDomain(),
        true
    );

    // 5) 결과 반환 cookies는 "accessToken", "refreshToken"을 저장하지 않고
    //  - sessionId로 처리해서 응답 반환
    Map<String, String> headers = getSuccessHeader();
    return AuthCallbackResponse.redirect(
        ex.getRedirectUrl(), headers, List.of(setCookie));
  }

  @Override
  public LogoutResponse logout(String sessionId) {
    // 1) 요청 받은 sessionId로 Session.getRefreshToken() 호출
    final String sessionType = AuthConstants.WEB_PREFIX;
    SessionSnapshot sessionSnapshot = sessionQueryOutboundPort.findById(
        GetSessionQuery.of(sessionId, sessionType));

    // 2) cognito 로그아웃 요청 /
    LogoutResult result = authService.logout(LogoutRequest.of(sessionId, sessionType));

    // 3) ddb session 삭제 또는 만료
    //  - 현재는 Web밖에 구현이 안되어있기에, Web으로 고정
    //  - 세션 조회 후, 삭제
    //  - 삭제는 deleteItem을 통한 완전 제거, 로그용으로 필요 없다고 생각
    sessionCommandOutboundPort.delete(
        DeleteSessionCommand.of(sessionSnapshot.getUserSub(), sessionType));

    // 4) 만료된 쿠키로 변경
    String deleteCookie = CookieUtils.buildCookie(
        AuthConstants.SESSION_ID, "", 0, result.getCookieDomain(), true);

    // 5) 반환
    Map<String, String> headers = getSuccessHeader();
    return LogoutResponse.success(
        Outcome.NO_CONTENT, "로그아웃 완료", headers, List.of(deleteCookie));
  }

  @Override
  public RefreshResponse refresh(RefreshRequest request) {
    // 1) 세션 조회
    final String sessionId = request.getSessionId();
    final String sessionType = AuthConstants.WEB_PREFIX;
    SessionSnapshot sessionSnapshot
        = sessionQueryOutboundPort.findById(GetSessionQuery.of(sessionId, sessionType));

    // 2) Cognito refresh 호출
    RefreshTokenResult result
        = authService.refresh(RefreshTokenRequest.of(
            sessionId, sessionType, sessionSnapshot.getRefreshToken()));

    // 3) IdToken에서 sub 추출
    String newTokenOfSub = identityParser.extractSub(result.getIdToken());

    // 4) sub 일치 검증
    if (!sessionSnapshot.getUserSub().equals(newTokenOfSub))
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);

    // 5) 새로운 Sub로의 유저 조회 - projection하고 싶다면, UserResult로
    User user = userService.findBySub(newTokenOfSub);

    // 6) 세션 갱신
    SessionSnapshot newSessionSnapshot
        = sessionCommandOutboundPort.upsert(UpsertSessionCommand.of(
        sessionSnapshot.getSessionId(),
        sessionType,
        user.getSub(),
        result.getRefreshToken(),
        result.getRefreshTtl()
    ));

    // 7) sessionId 쿠키 재설정
    int refreshTtlSec = (int) newSessionSnapshot.getRefreshTtl();
    String setCookie = CookieUtils.buildCookie(
        AuthConstants.SESSION_ID,
        newSessionSnapshot.getSessionId(),
        refreshTtlSec,
        result.getCookieDomain(),
        true
    );

    // 8) 응답 반환
    Map<String, String> headers = getSuccessHeader();
    return RefreshResponse.success(
        Outcome.OK,
        "세션 갱신 완료",
        headers,
        List.of(setCookie),
        newSessionSnapshot.getSessionId()
    );
  }

  // oidcConfig 예열
  @Override
  public void warmup() {
    authService.warmup();
  }

  private Map<String, String> getSuccessHeader(){
    return Map.of(
        "Pragma", "no-cache",
        "Cache-Control", "no-store");
  }
}
