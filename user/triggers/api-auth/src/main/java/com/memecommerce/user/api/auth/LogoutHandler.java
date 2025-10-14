package com.memecommerce.user.api.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.jwt.CookieUtils;
import com.memecommerce.common.sessions.entity.Session;
import com.memecommerce.common.sessions.factory.SessionFactory;
import com.memecommerce.common.sessions.service.SessionServiceV1;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import com.memecommerce.common.warmup.http.WarmupHttp;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.user.api.auth.utils.AuthConstants;
import com.memecommerce.user.api.auth.utils.NetSanitizers;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LogoutHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  /**
   * Cognito domain은 custom domain으로 사용하지 말 것 -> 전파 시간에 따라 0.3s~0.6s 지연 가능성
   * COGNITO_DOMAIN : https://dev.auth.ap-northeast-2.amazoncognito.com
   * COGNITO_CLIENT_ID : masking info
   * COGNITO_CLIENT_SECRET : masking info
   * */
  private final String domain = System.getenv().getOrDefault(
      AuthConstants.COGNITO_DOMAIN, "dev.baegobiseu.com");
  private final String CLIENT_ID
      = System.getenv(AuthConstants.COGNITO_CLIENT_ID);
  private static final String CLIENT_SECRET
      = System.getenv(AuthConstants.COGNITO_CLIENT_SECRET);
  private final String COOKIE_DOMAIN
      = System.getenv(AuthConstants.COOKIE_DOMAIN);
  private static final String COGNITO_DOMAIN
      = System.getenv(AuthConstants.COGNITO_DOMAIN);
  private static final String DOMAIN
      = NetSanitizers.sanitizeDomain(COGNITO_DOMAIN);
  private static final URI OIDC_CONFIG =
      (DOMAIN != null && !DOMAIN.isBlank())
          ? URI.create(DOMAIN + AuthConstants.WELL_KNOWN_OPENID_CONFIGURATION) : null;

  static {
    try {
      WarmupCore.base();
      if (OIDC_CONFIG != null) WarmupHttp.touch(OIDC_CONFIG);

      String sessionsTable = System.getenv().getOrDefault("SESSIONS_TABLE", "memecommerce-sessions");
      if (sessionsTable != null && !sessionsTable.isBlank()) {
        WarmupDdb.warmup(AwsClients.DDB, sessionsTable, "userSub");
      }
      log.info("LogoutHandler primed: oidc={}", OIDC_CONFIG);
    } catch (Throwable t) {
      log.warn("LogoutHandler priming failed: {}", t.toString());
    }
  }

  private final SessionServiceV1 sessionStore;

  public LogoutHandler() { this(SessionFactory.getInstance()); }
  public LogoutHandler(SessionServiceV1 sessionStore) { this.sessionStore = sessionStore; }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    try {
      // 1. API Gateway event에서 cookies 추출
      var cookies
          = CookieUtils.parseCookies(
              event.getCookies(), CookieUtils.headerCookie(event));
      String sessionId = cookies.get(AuthConstants.SESSION_ID);

      log.info("sessionId : {}", sessionId);
      // 1-1. 조건에 따른 분기
      if (sessionId != null && !sessionId.isBlank()) {
        Session sessionRecord = sessionStore.findById(sessionId);
        if(Objects.isNull(sessionRecord)){
          return GatewayResponsesV2.toGateway(
              GatewayHttpResponse.jsonError(
                  400, "JSON-ERROR", "sessionId로 찾을 수 없습니다."));
        }
        log.info("sessionRecord : {}", GatewayHttpResponse.toJson(sessionRecord));
        // 1-2. Cognito revoke (refresh 우선 폐기) — 세션 저장소 or 쿠키에서 확보
        String refreshToken = sessionRecord.getRefreshToken();
        String sessionType = sessionRecord.getSessionType();
        log.info("sessionRecord.getRefreshToken() : {}", refreshToken);
        log.info("sessionRecord.getSessionType() : {}", sessionType);

        if (refreshToken != null && !refreshToken.isBlank()) {
          revokeCognitoToken(refreshToken);
        }
        sessionStore.revoke(
            sessionRecord.getUserSub(), "web");
      }

      // 2 쿠키가 존재했고 , Clients에 존재하는 쿠키 만료 (Max-Age=0)
      String deleteCookie =
          CookieUtils.buildCookie(AuthConstants.SESSION_ID,
              "", 0, COOKIE_DOMAIN, Boolean.TRUE);
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.noContentWithCreds().withCookie(deleteCookie));

    } catch (Exception e) {
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(400, "JSON-ERROR", e.getMessage()));
    }
  }

  // 의미를 확실하게 하기 위해 이름 수정
  private void revokeCognitoToken(String refreshToken) throws Exception {
    String url = domain + AuthConstants.OAUTH2_REVOKE_URL;
    var form = new StringBuilder()
        .append("token=").append(CookieUtils.urlEnc(refreshToken))
        .append("&client_id=").append(CookieUtils.urlEnc(CLIENT_ID));

    var reqBuilder = HttpRequest.newBuilder(URI.create(url))
        .header(AuthConstants.CONTENT_TYPE, AuthConstants.APPLICATION_X_WWW_FORM_URLENCODED)
        .POST(HttpRequest.BodyPublishers.ofString(form.toString(), StandardCharsets.UTF_8));

    if (CLIENT_SECRET != null && !CLIENT_SECRET.isBlank()) {
      String basic = Base64.getEncoder()
          .encodeToString((CLIENT_ID + ":" + CLIENT_SECRET)
              .getBytes(StandardCharsets.UTF_8));
      reqBuilder.header(
          AuthConstants.AUTHORIZATION, AuthConstants.BASIC + basic);
    }

    HttpClient.newHttpClient().send(
        reqBuilder.build(), HttpResponse.BodyHandlers.discarding());
  }
}
