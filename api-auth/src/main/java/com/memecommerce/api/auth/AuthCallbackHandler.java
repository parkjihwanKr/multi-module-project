package com.memecommerce.api.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.api.auth.dto.Tokens;
import com.memecommerce.api.auth.utils.AuthConstants;
import com.memecommerce.global.common.ApiResponses;
import com.memecommerce.global.sessions.Session;
import com.memecommerce.global.sessions.SessionStoreV1;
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
import org.json.JSONObject;

public class AuthCallbackHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final String domain
      = System.getenv(AuthConstants.COGNITO_DOMAIN);
  private final String clientId
      = System.getenv(AuthConstants.CLIENT_ID);
  private final String clientSecret
      = System.getenv(AuthConstants.CLIENT_SECRET);
  private final String redirectUri
      = System.getenv(AuthConstants.REDIRECT_URI);
  private final String redirectAfter
      = System.getenv(AuthConstants.REDIRECT_AFTER_LOGIN);
  private final String cookieDomain
      = System.getenv(AuthConstants.COOKIE_DOMAIN);
  private final boolean usePkce = Boolean.parseBoolean(
      Optional.ofNullable(System.getenv(AuthConstants.USE_PKCE)).orElse("true"));
  private final boolean secureCookie = true;

  private final SessionStoreV1 sessionStore = SessionStoreV1.defaultClient();

  // #3 테스트
  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context){
    try {
      Map<String, String> qp
          = Optional.ofNullable(event.getQueryStringParameters())
          .orElse(Map.of());
      String code = qp.get(AuthConstants.CODE);
      String state = qp.get(AuthConstants.STATE);
      if (code == null || code.isBlank()){
        return ApiResponses.badRequest("missing code");
      }

      // #1 code_verifier 조건부 검사
      String codeVerifier = null;
      if (usePkce) {
        var cookies = CookieUtils.parseCookies(event.getCookies(), CookieUtils.headerCookie(event));
        codeVerifier = cookies.get(AuthConstants.CODE_VERIFIER);
        if (codeVerifier == null) {
          return ApiResponses.badRequest("missing code_verifier");
        }
      }

      // #2 토큰 교환
      Tokens tokens = exchangeAuthCode(code, codeVerifier);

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
          AuthConstants.SESSION_ID, session.id(), session.sessionTtlSec(), cookieDomain, /*secure*/true
      ));
      return ApiResponses.redirect302(
          (redirectAfter != null ? redirectAfter : redirectUri), setCookies);
    }catch (Exception e) {
      return ApiResponses.serverError(e.getMessage());
    }
  }

  private Tokens exchangeAuthCode(String code, String codeVerifier) throws Exception {
    String tokenUrl = domain + AuthConstants.OAUTH2_TOKEN_URL;
    var form = new StringBuilder()
        .append(AuthConstants.GRANT_TYPE+"="+AuthConstants.AUTHORIZATION_CODE)
        .append("&"+AuthConstants.CLIENT_CODE+"=")
        .append(CookieUtils.urlEnc(clientId))
        .append("&"+AuthConstants.CODE+"=")
        .append(CookieUtils.urlEnc(code))
        .append("&"+AuthConstants.REDIRECT_URI+"=")
        .append(CookieUtils.urlEnc(redirectUri));

    if (usePkce && codeVerifier != null) {
      form.append("&"+AuthConstants.CODE_VERIFIER+"=")
          .append(CookieUtils.urlEnc(codeVerifier));
    }

    var reqBuilder = HttpRequest.newBuilder(URI.create(tokenUrl))
        .header(
            AuthConstants.CONTENT_TYPE,
            AuthConstants.APPLICATION_X_WWW_FORM_URLENCODED)
        .POST(HttpRequest.BodyPublishers.ofString(
            form.toString(), StandardCharsets.UTF_8));

    if (clientSecret != null && !clientSecret.isBlank()) {
      String basic = Base64.getEncoder()
          .encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
      reqBuilder.header(AuthConstants.AUTHORIZATION, AuthConstants.BASIC + basic);
    }

    var res = HttpClient.newHttpClient()
        .send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString());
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
  }
}
