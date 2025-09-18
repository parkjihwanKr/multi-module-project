package com.memecommerce.user.api.auth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.user.api.auth.dto.Tokens;
import com.memecommerce.user.api.auth.utils.AuthConstants;
import com.memecommerce.common.sessions.entity.SessionDto;
import com.memecommerce.common.sessions.entity.Session;
import com.memecommerce.common.sessions.factory.SessionFactory;
import com.memecommerce.common.sessions.service.SessionServiceV1;
import com.memecommerce.common.jwt.CookieUtils;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import software.amazon.awssdk.http.HttpStatusCode;

@Slf4j
public class RefreshHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  /**
   * Cognito domain은 custom domain으로 사용하지 말 것 -> 전파 시간에 따라 0.3s~0.6s 지연 가능성
   * COGNITO_DOMAIN : https://dev.auth.ap-northeast-2.amazoncognito.com
   * COGNITO_CLIENT_ID : masking info
   * COGNITO_CLIENT_SECRET : masking info
   * COOKIE_DOMAIN : .dev.baegobiseu.com
   * */
  private final String domain = System.getenv(AuthConstants.COGNITO_DOMAIN);
  private final String clientId = System.getenv(AuthConstants.COGNITO_CLIENT_ID);
  private final String clientSecret = System.getenv(AuthConstants.COGNITO_CLIENT_SECRET);
  private final String cookieDomain = System.getenv(AuthConstants.COOKIE_DOMAIN);
  private final boolean secureCookie = true;

  private final SessionServiceV1 sessionStore;

  public RefreshHandler() { this(SessionFactory.getInstance()); }
  public RefreshHandler(SessionServiceV1 sessionStore) { this.sessionStore = sessionStore; }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    try {
      var cookies
          = CookieUtils.parseCookies(event.getCookies(), CookieUtils.headerCookie(event));

      log.info("{}", cookies);
      log.info("{}", GatewayHttpResponse.toJson(cookies));

      // 위의 jwt token을 저장하고 있지 않는 형태에서 왜? jwtSub라는 메서드가 존재했는지?
      String sessionId = cookies.get(AuthConstants.SESSION_ID);
      log.info("sessionId: {}", sessionId);
      if (sessionId == null || sessionId.isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.UNAUTHORIZED,
                "UNAUTHORIZED", "missing cookie sessionId"));
      }

      // 1) 세션 조회 → refresh_token 확보
      Session sessionRecord = null;
      try{
        sessionRecord = sessionStore.findById(sessionId);
        log.info("sessionRecord: {}", GatewayHttpResponse.toJson(sessionRecord));
      }catch (RuntimeException e) {
        log.warn("SESSION-ERROR : "+e.getMessage());
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(HttpStatusCode.NOT_FOUND,
                "SESSION-ERROR", e.getMessage()));
      }

      // 2) Cognito에 refresh grant
      Tokens newTokens = refreshWithCognito(sessionRecord.getRefreshToken());
      log.info("newTokens: {}", GatewayHttpResponse.toJson(newTokens));

      // 3) 세션 회전(단일 세션: userSub 기준 Upsert)
      SessionDto rotatedTokenDto = sessionStore.rotate(
          sessionRecord.getUserSub(), newTokens.refreshToken(), newTokens.expiresInSec());
      log.info("rotatedTokenDto: {}", GatewayHttpResponse.toJson(rotatedTokenDto));

      // 4) 쿠키 재설정
      List<String> setCookies = new ArrayList<>();
      // 단일 세션 정책에서는 SESSION_ID 값을 userSub로 두면 findByUserSub 흐름이 일관됩니다.
      setCookies.add(CookieUtils.buildCookie(
          AuthConstants.SESSION_ID, sessionRecord.getUserSub(),
          rotatedTokenDto.sessionTtlSec(), cookieDomain, secureCookie));
      log.info("setCookies: {}", GatewayHttpResponse.toJson(setCookies));

      // 응답 바디를 처리를 해야할지?
      var body = new JSONObject()
          .put(AuthConstants.OK, true)
          .put(AuthConstants.EXPIRES_IN, newTokens.expiresInSec())
          .toString();
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonOkWithCreds(body).withCookies(setCookies));
    } catch (Exception e) {
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(
              HttpStatusCode.INTERNAL_SERVER_ERROR,
              "SERVER-ERROR", e.getMessage()));
    }
  }

  private Tokens refreshWithCognito(String refreshToken) throws Exception {
    String tokenUrl = domain + AuthConstants.OAUTH2_TOKEN_URL;

    var form = new StringBuilder()
        .append("grant_type=").append(AuthConstants.REFRESH_TOKEN)
        .append("&client_id=").append(CookieUtils.urlEnc(clientId))
        .append("&refresh_token=").append(CookieUtils.urlEnc(refreshToken));

    var reqBuilder = HttpRequest.newBuilder(URI.create(tokenUrl))
        .header(AuthConstants.CONTENT_TYPE, AuthConstants.APPLICATION_X_WWW_FORM_URLENCODED)
        .POST(HttpRequest.BodyPublishers.ofString(form.toString(), StandardCharsets.UTF_8));

    if (clientSecret != null && !clientSecret.isBlank()) {
      String basic = Base64.getEncoder().encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
      reqBuilder.header(AuthConstants.AUTHORIZATION, AuthConstants.BASIC + basic);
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
        json.optString(AuthConstants.REFRESH_TOKEN, refreshToken),
        json.optInt(AuthConstants.EXPIRES_IN, 600)
    );
  }
}
