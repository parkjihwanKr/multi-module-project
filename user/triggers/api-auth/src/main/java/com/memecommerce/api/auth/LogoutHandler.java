package com.memecommerce.api.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.api.auth.utils.AuthConstants;
import com.memecommerce.common.http.GatewayHttpResponse;
import com.memecommerce.common.http.Json;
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
      // 1. API Gateway event에서 cookies 추출
      context.getLogger().log("진입");
      var cookies
          = CookieUtils.parseCookies(
              event.getCookies(), CookieUtils.headerCookie(event));
      String sessionId = cookies.get(AuthConstants.SESSION_ID);
      context.getLogger().log("쿠키 : "+cookies);

      context.getLogger().log("sessionId : "+sessionId);
      context.getLogger().log("cookies : "+cookies);
      // 1-1. 조건에 따른 분기
      if (sessionId != null && !sessionId.isBlank()) {
        Session sessionRecord = sessionStore.findById(sessionId);
        // 1-2. Cognito revoke (refresh 우선 폐기) — 세션 저장소 or 쿠키에서 확보
        String refreshToken = sessionRecord.getRefreshToken();
        context.getLogger().log("sessionRecord : "+ Json.toJson(sessionRecord));
        context.getLogger().log("refreshToken : "+refreshToken);

        String userSub = sessionRecord.getUserSub();
        context.getLogger().log("userSub in record : "+userSub);
        if (refreshToken != null && !refreshToken.isBlank()) {
          revokeCognitoToken(refreshToken);
        }
        sessionStore.revoke(
            sessionRecord.getUserSub(), sessionRecord.getSessionType());
        context.getLogger().log("revoke까지 완료");
      }

      // 2 쿠키가 존재했고 , Clients에 존재하는 쿠키 만료 (Max-Age=0)
      String deleteCookie =
          CookieUtils.buildCookie(AuthConstants.SESSION_ID,
              "", 0, cookieDomain, secureCookie);
      context.getLogger().log("deleteCookie : "+Json.toJson(deleteCookie));
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.noContentWithCreds().withCookie(deleteCookie));

    } catch (Exception e) {
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(400, "JSON-ERROR", e.getMessage()));
    }
  }

  // 의미를 확실하게 하기 위해 이름 수정
  private void revokeCognitoToken(String refreshToken) throws Exception {
    System.out.println("테스트 폼");
    String url = domain + AuthConstants.OAUTH2_REVOKE_URL;
    var form = new StringBuilder()
        .append("token=").append(CookieUtils.urlEnc(refreshToken))
        .append("&client_id=").append(CookieUtils.urlEnc(clientId));

    System.out.println("테스트 URI");
    var reqBuilder = HttpRequest.newBuilder(URI.create(url))
        .header(AuthConstants.CONTENT_TYPE, AuthConstants.APPLICATION_X_WWW_FORM_URLENCODED)
        .POST(HttpRequest.BodyPublishers.ofString(form.toString(), StandardCharsets.UTF_8));

    if (clientSecret != null && !clientSecret.isBlank()) {
      String basic = Base64.getEncoder().encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
      reqBuilder.header(AuthConstants.AUTHORIZATION, AuthConstants.BASIC + basic);
    }

    System.out.println("테스트 보내기");
    HttpClient.newHttpClient().send(
        reqBuilder.build(), HttpResponse.BodyHandlers.discarding());
    System.out.println("테스트 코그니토 REVOKE 토큰 끝");
  }

}
