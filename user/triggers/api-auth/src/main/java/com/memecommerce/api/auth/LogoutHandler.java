package com.memecommerce.api.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.api.auth.utils.AuthConstants;
import com.memecommerce.common.http.GatewayHttpResponse;
import com.memecommerce.common.sessions.entity.Session;
import com.memecommerce.common.sessions.factory.SessionFactory;
import com.memecommerce.common.sessions.service.SessionServiceV1;
import com.memecommerce.common.utils.CookieUtils;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.json.JSONObject;

public class LogoutHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final String domain = System.getenv().getOrDefault(
      AuthConstants.COGNITO_DOMAIN, "dev.baegobiseu.com");
  private final String clientId = System.getenv(AuthConstants.COGNITO_CLIENT_ID);
  private final String clientSecret = System.getenv(AuthConstants.COGNITO_CLIENT_SECRET);
  private final String cookieDomain = System.getenv(AuthConstants.COOKIE_DOMAIN);
  private final boolean secureCookie = true;

  private final SessionServiceV1 sessionStore;

  public LogoutHandler() { this(SessionFactory.getInstance()); }
  public LogoutHandler(SessionServiceV1 sessionStore) { this.sessionStore = sessionStore; }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    try {
      var cookies = CookieUtils.parseCookies(event.getCookies(), CookieUtils.headerCookie(event));
      String sessionId = cookies.get(AuthConstants.SESSION_ID);

      if (sessionId != null && !sessionId.isBlank()) {
        Session sessionRecord = sessionStore.findById(sessionId);
        // 1) Cognito revoke (refresh 우선 폐기) — 세션 저장소 or 쿠키에서 확보
        String refreshToken = sessionRecord.getRefreshToken();
        if(sessionRecord != null){
          if (refreshToken != null && !refreshToken.isBlank()) {
            revoke(refreshToken);                                    // Cognito revoke
          }
        }
        sessionStore.revoke(sessionRecord.getUserSub(), sessionId);
      }

      // 3) 쿠키 삭제 (Max-Age=0)
      String deleteCookie =
          CookieUtils.buildCookie(AuthConstants.SESSION_ID,
              "", 0, cookieDomain, secureCookie);
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.noContentWithCreds().withCookie(deleteCookie));

    } catch (Exception e) {
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(400, "Json parser error", e.getMessage()));
    }
  }

  private void revoke(String refreshToken) throws Exception {
    String url = domain + AuthConstants.OAUTH2_REVOKE_URL;
    var form = new StringBuilder()
        .append("token=").append(CookieUtils.urlEnc(refreshToken))
        .append("&client_id=").append(CookieUtils.urlEnc(clientId));

    var reqBuilder = HttpRequest.newBuilder(URI.create(url))
        .header(AuthConstants.CONTENT_TYPE, AuthConstants.APPLICATION_X_WWW_FORM_URLENCODED)
        .POST(HttpRequest.BodyPublishers.ofString(form.toString(), StandardCharsets.UTF_8));

    if (clientSecret != null && !clientSecret.isBlank()) {
      String basic = Base64.getEncoder().encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
      reqBuilder.header(AuthConstants.AUTHORIZATION, AuthConstants.BASIC + basic);
    }
    HttpClient.newHttpClient().send(
        reqBuilder.build(), HttpResponse.BodyHandlers.discarding());
  }

  /** JWT(헤더.페이로드.서명)에서 sub 추출 (검증 없이 파싱만) */
  private static String jwtSub(String jwt) {
    try {
      if (jwt == null || jwt.isBlank()) return null;
      String[] p = jwt.split("\\.");
      if (p.length < 2) return null;
      String payload = new String(java.util.Base64.getUrlDecoder().decode(p[1]), StandardCharsets.UTF_8);
      return new JSONObject(payload).optString("sub", null);
    } catch (Exception e) {
      return null;
    }
  }
}
