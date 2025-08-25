package com.memecommerce.api.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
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
import java.util.Base64;
import java.util.List;
import java.util.Optional;

public class LogoutHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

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

  public LogoutHandler() {
    this(SessionStoreFactory.fromEnv());
  }

  public LogoutHandler(SessionStoreServiceV1 sessionStore) {
    this.sessionStore = sessionStore;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    try {
      var cookies = CookieUtils.parseCookies(
          event.getCookies(), CookieUtils.headerCookie(event));
      String sessionId = cookies.get(AuthConstants.SESSION_ID);

      if (sessionId != null) {
        Optional<Session> sessOpt = sessionStore.findById(sessionId);
        if (sessOpt.isPresent()) {
          // 1) Cognito revoke (refresh 우선 폐기)
          String refresh = sessOpt.get().getRefreshToken();
          if (refresh != null && !refresh.isBlank()) {
            revoke(refresh);
          }
          // 2) 세션 폐기
          sessionStore.revoke(sessionId);
        }
      }

      // 3) 쿠키 삭제 (Max-Age=0)
      List<String> deleteCookies = List.of(
          CookieUtils.buildCookie(
              AuthConstants.SESSION_ID, "", 0, cookieDomain, secureCookie),
          CookieUtils.buildCookie(
              AuthConstants.ACCESS_TOKEN, "", 0, cookieDomain, secureCookie),
          CookieUtils.buildCookie(
              AuthConstants.ID_TOKEN, "", 0, cookieDomain, secureCookie),
          CookieUtils.buildCookie(
              AuthConstants.REFRESH_TOKEN, "", 0, cookieDomain, secureCookie)
      );

      // 204 에러
      return ApiResponses.noContentWithCookie(deleteCookies);

    } catch (Exception e) {
      return ApiResponses.serverErrorWithDetails(
          AuthConstants.CONTENT_TYPE,
          AuthConstants.APPLICATION_JSON, e.getMessage());
    }
  }

  private void revoke(String refreshToken) throws Exception {
    String url = domain + AuthConstants.OAUTH2_REVOKE_URL;
    var form = new StringBuilder()
        .append("token=").append(CookieUtils.urlEnc(refreshToken))
        .append("&client_id=").append(CookieUtils.urlEnc(clientId));

    var reqBuilder = HttpRequest.newBuilder(URI.create(url))
        .header(
            AuthConstants.CONTENT_TYPE,
            AuthConstants.APPLICATION_X_WWW_FORM_URLENCODED)
        .POST(HttpRequest.BodyPublishers.ofString(form.toString(), StandardCharsets.UTF_8));

    if (clientSecret != null && !clientSecret.isBlank()) {
      String basic = Base64.getEncoder().encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
      reqBuilder.header(
          AuthConstants.AUTHORIZATION, AuthConstants.BASIC + basic);
    }

    HttpClient.newHttpClient()
        .send(reqBuilder.build(),
            HttpResponse.BodyHandlers.discarding());
  }
}
