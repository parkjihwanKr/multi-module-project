package com.memecommerce.api.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.api.auth.dto.Tokens;
import com.memecommerce.api.auth.utils.AuthConstants;
import com.memecommerce.global.common.ApiResponses;
import com.memecommerce.global.sessions.entity.Session;
import com.memecommerce.global.sessions.factory.SessionStoreFactory;
import com.memecommerce.global.sessions.service.SessionStoreServiceV1;
import com.memecommerce.global.utils.CookieUtils;
import com.memecommerce.global.utils.JwtUtils;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;

@Slf4j
public class AuthCallbackHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  // #2 테스트
  private final String domain
      = System.getenv(AuthConstants.COGNITO_DOMAIN);
  private final String clientId
      = Optional.ofNullable(System.getenv(
          AuthConstants.COGNITO_CLIENT_ID)).map(String::trim).orElse(null);
  private final String clientSecret
      = Optional.ofNullable(System.getenv(
          AuthConstants.COGNITO_CLIENT_SECRET)).map(String::trim).orElse(null);
  private final String redirectUri
      = System.getenv(AuthConstants.REDIRECT_URI);
  private final String redirectAfter
      = System.getenv(AuthConstants.REDIRECT_AFTER_LOGIN);
  private final String cookieDomain
      = System.getenv(AuthConstants.COOKIE_DOMAIN);

  private final SessionStoreServiceV1 sessionStore;

  // 기본 생성자 주입을 하여 처리한다면, 람다는 인자 있는 생성자만 생성할 수 있기에 에러
  public AuthCallbackHandler() {
    this(SessionStoreFactory.fromEnv());
  }

  public AuthCallbackHandler(SessionStoreServiceV1 sessionStore) {
    this.sessionStore = sessionStore;
  }
  // #3 테스트
  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context){
    try {
      Map<String, String> qp
          = Optional.ofNullable(event.getQueryStringParameters())
          .orElse(Map.of());
      String code = qp.get(AuthConstants.CODE);
      if (code == null || code.isBlank()){
        return ApiResponses.badRequest("missing code");
      }

      // #2 토큰 교환
      Tokens tokens = exchangeAuthCode(code, null);

      // #3 refresh_token 필수 가드
      if (tokens.refreshToken() == null
          || tokens.refreshToken().isBlank()) {
        // 필요 시 문제상황 로깅
        return ApiResponses.serverError(
            "refresh_token not issued");
      }
      // #4 ttl 설정
      int refreshTtlSec = Integer.parseInt(
          Optional.ofNullable(System.getenv(AuthConstants.REFRESH_TTL_SEC))
              .orElse(AuthConstants.DEFAULT_REFRESH_TTL_SEC));

      // #5 세션 생성
      Session session = sessionStore.create(
          JwtUtils.getSub(tokens.idToken()), tokens.refreshToken(), refreshTtlSec);

      // #6 리다이렉트 & 쿠키
      List<String> setCookies = new ArrayList<>();
      setCookies.add(CookieUtils.buildCookie(
          AuthConstants.SESSION_ID, session.getId(), session.sessionTtlSec(), cookieDomain, /*secure*/true
      ));

      return ApiResponses.redirect302(
          (redirectAfter != null ? redirectAfter : redirectUri), setCookies);
    }catch (Exception e) {
      return ApiResponses.serverError(e.getMessage());
    }
  }

  // #2 환경 변수 초기화 되는지 테스트
  private Tokens exchangeAuthCode(String code, String ignored) throws Exception {
    try{
      log.info("domain={}, clientId={}, redirectUri={}", domain, clientId, redirectUri);
      if (domain == null || clientId == null || redirectUri == null) {
        ApiResponses.serverErrorWithDetails(
            AuthConstants.CONTENT_TYPE,
            AuthConstants.APPLICATION_JSON,
            "Missing env: COGNITO_DOMAIN/CLIENT_ID/REDIRECT_URI");
      }

      // #1 테스트
      String tokenUrl = domain + AuthConstants.OAUTH2_TOKEN_URL;
      String encCode     = CookieUtils.urlEnc(code);
      String encClientId = CookieUtils.urlEnc(clientId);
      String encRedirect = CookieUtils.urlEnc(redirectUri);

      boolean hasSecret  = (clientSecret != null && !clientSecret.isBlank());

      StringBuilder form = new StringBuilder()
          .append("grant_type=authorization_code")
          .append("&code=").append(encCode)
          .append("&redirect_uri=").append(encRedirect);

      log.info("form={}", form);
      log.info("tokenUrl={}", tokenUrl);

      var reqBuilder = HttpRequest.newBuilder(URI.create(tokenUrl))
          .header(AuthConstants.CONTENT_TYPE, AuthConstants.APPLICATION_X_WWW_FORM_URLENCODED);

      log.info("requestBuilder={}", reqBuilder);
      log.info("clientSecret.isBlanck={}", clientSecret.isBlank());

      if (hasSecret) {
        // confidential: Basic 헤더만 사용. (폼에 client_secret 넣지 않음)
        String basic = Base64.getEncoder().encodeToString(
            (clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
        reqBuilder.header(AuthConstants.AUTHORIZATION, AuthConstants.BASIC + basic);
        form.append("&client_id=").append(encClientId);
      } else {
        // public+PKCE일 때만: client_id + code_verifier 필요
        form.append("&client_id=").append(encClientId);
        // form.append("&code_verifier=").append(CookieUtils.urlEnc(codeVerifier));
      }

      var req = reqBuilder.POST(HttpRequest.BodyPublishers.ofString(
          form.toString(), StandardCharsets.UTF_8)).build();

      HttpResponse<String> res;
      try {
        res = HttpClient.newBuilder()
            .connectTimeout(java.time.Duration.ofSeconds(3))
            .build()
            .send(req, HttpResponse.BodyHandlers.ofString());
      } catch (Exception e) {
        log.error("HTTP call to Cognito failed: {}", domain + AuthConstants.OAUTH2_TOKEN_URL, e);
        throw e;
      }

      log.info("res={}",res);
      log.error("tokenUrl={}, clientId={}, hasSecret={}, redirectUri={}, status={}, body={}",
          domain + "/oauth2/token", clientId, (clientSecret != null && !clientSecret.isBlank()),
          redirectUri, res.statusCode(), res.body());

      if (res.statusCode() != 200){
        throw new RuntimeException(
            "token exchange failed: " + res.body());
      }

      var json = new JSONObject(res.body());
      return new Tokens(
          json.getString(AuthConstants.ACCESS_TOKEN),
          json.optString(AuthConstants.ID_TOKEN, null),
          json.optString(AuthConstants.REFRESH_TOKEN, null),
          json.optInt(AuthConstants.EXPIRES_IN, 3600)
      );
    }catch (Exception e) {
      log.error("AuthCallback error", e); // 스택트레이스 포함
      String msg = (e.getMessage() != null) ? e.getMessage() : e.getClass().getSimpleName();
      ApiResponses.serverError(msg);
    }
    return null;
  }
}
