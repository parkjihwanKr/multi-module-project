package com.memecommerce.api.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.api.auth.dto.Tokens;
import com.memecommerce.api.auth.utils.AuthConstants;
import com.memecommerce.common.response.ApiResponses;
import com.memecommerce.common.sessions.entity.Session;
import com.memecommerce.common.sessions.factory.SessionStoreFactory;
import com.memecommerce.common.sessions.service.SessionStoreServiceV1;
import com.memecommerce.common.utils.CookieUtils;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import org.json.JSONObject;

public class RefreshHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final String domain
      = System.getenv(AuthConstants.COGNITO_DOMAIN);
  private final String clientId
      = System.getenv(AuthConstants.COGNITO_CLIENT_ID);
  private final String clientSecret
      = System.getenv(AuthConstants.COGNITO_CLIENT_SECRET);
  private final String cookieDomain
      = System.getenv(AuthConstants.COOKIE_DOMAIN);
  private final boolean secureCookie = true;

  private final SessionStoreServiceV1 sessionStore;

  public RefreshHandler() {
    this(SessionStoreFactory.fromEnv());
  }

  public RefreshHandler(SessionStoreServiceV1 sessionStore) {
    this.sessionStore = sessionStore;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    try {
      var cookies = CookieUtils.parseCookies(
          event.getCookies(), CookieUtils.headerCookie(event));
      String sessionId = cookies.get(AuthConstants.SESSION_ID);
      if (sessionId == null) {
        return ApiResponses.unauthorized("missing session");
      }

      // 1) 세션 조회 → refresh_token 확보
      Optional<Session> sessOpt = sessionStore.findById(sessionId);
      if (sessOpt.isEmpty()){
        return ApiResponses.unauthorized("invalid session");
      }
      Session sess = sessOpt.get();

      // 2) Cognito에 refresh grant
      Tokens newTokens = refreshWithCognito(sess.getRefreshToken());

      // 3) 세션 회전(저장소 업데이트)
      // String sessionId, String newRefreshToken, int ttlSec
      Session rotated
          = sessionStore.rotate(
              sessionId, newTokens.refreshToken(), newTokens.expiresInSec());

      // 4) (필요 시) access 만료 시간을 내려주거나, session_id만 유지
      List<String> setCookies = new ArrayList<>();
      setCookies.add(CookieUtils.buildCookie(
          AuthConstants.SESSION_ID, rotated.getSessionId(),
          rotated.sessionTtlSec(), cookieDomain, secureCookie));

      // 응답
      var body = new JSONObject()
          .put(AuthConstants.OK, true)
          .put(AuthConstants.EXPIRES_IN, newTokens.expiresInSec())
          .toString();
      return ApiResponses.okJsonWithCookies(body, setCookies);

    } catch (Exception e) {
      return ApiResponses.serverError(e.getMessage());
    }
  }

  private Tokens refreshWithCognito(String refreshToken) throws Exception {
    String tokenUrl = domain + AuthConstants.OAUTH2_TOKEN_URL;

    var form = new StringBuilder()
        .append("grant_type=").append(AuthConstants.REFRESH_TOKEN)
        .append("&client_id=")
        .append(CookieUtils.urlEnc(clientId))
        .append("&refresh_token=")
        .append(CookieUtils.urlEnc(refreshToken));

      var reqBuilder = HttpRequest.newBuilder(URI.create(tokenUrl))
        .header(
            AuthConstants.CONTENT_TYPE,
            AuthConstants.APPLICATION_X_WWW_FORM_URLENCODED)
        .POST(HttpRequest.BodyPublishers.ofString(
            form.toString(), StandardCharsets.UTF_8));

    if (clientSecret != null && !clientSecret.isBlank()) {
      String basic = Base64.getEncoder().encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
      reqBuilder.header(
          AuthConstants.AUTHORIZATION, AuthConstants.BASIC + basic);
    }

    var res = HttpClient.newHttpClient().send(
        reqBuilder.build(), HttpResponse.BodyHandlers.ofString());
    if (res.statusCode() != 200){
      throw new RuntimeException("refresh failed: " + res.body());
    }

    var json = new JSONObject(res.body());
    return new Tokens(
        json.getString(AuthConstants.ACCESS_TOKEN),
        json.optString(AuthConstants.ID_TOKEN, null),
        json.optString(AuthConstants.REFRESH_TOKEN, refreshToken) /* 회전 안 줄 수도 있음 */,
        json.optInt(AuthConstants.EXPIRES_IN, 600)
    );
  }
}

