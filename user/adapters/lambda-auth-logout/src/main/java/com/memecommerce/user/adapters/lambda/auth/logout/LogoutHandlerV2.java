package com.memecommerce.user.adapters.lambda.auth.logout;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.auth.CookieUtils;
import com.memecommerce.platform.lambda.http.auth.OriginValidator;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.GatewayHttpResponse;
import com.memecommerce.platform.lambda.http.response.GatewayResponsesV2;
import com.memecommerce.user.adapters.lambda.auth.logout.constants.AuthLambdaConstants.Cookie;
import com.memecommerce.user.auth.contract.app.AuthLogoutApplicationServiceV1;
import com.memecommerce.user.auth.contract.usecase.response.LogoutResponse;
import com.memecommerce.user.wiring.auth.logout.AuthLogoutWiring;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda name : logout-adapters-${DeployEnv}
 * Route Path  : POST /v1/auth/logout
 */
@Slf4j
public final class LogoutHandlerV2
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final AuthLogoutApplicationServiceV1 authApplicationService;

  public LogoutHandlerV2() {
    this(AuthLogoutWiring.applicationService());
  }

  public LogoutHandlerV2(AuthLogoutApplicationServiceV1 authApplicationService){
    this.authApplicationService = authApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    log.info("lambda qualifier version={}", context == null ? null : context.getFunctionVersion());

    try {
      // 1) 세션 쿠키 추출
      if (event == null) {
        throw new IllegalArgumentException("event is required");
      }
      var request = new ApiGwV2RequestAdapter(event);

      // 1) 쿠키를 사용하는 요청의 출처를 검증
      OriginValidator.requireAllowedOrigin(request.headers(), System.getenv("CORS_ORIGIN"));

      Map<String, String> cookies = CookieUtils.getCookies(event.getCookies());
      String sessionId = cookies.get(Cookie.SESSION_ID);
      if (sessionId == null || sessionId.isBlank()) {
        sessionId = CookieUtils.extractCookie(request.headers(), Cookie.SESSION_ID);
      }
      if (sessionId == null || sessionId.isBlank()) {
        sessionId = cookies.get(Cookie.LEGACY_SESSION_ID);
      }
      if (sessionId == null || sessionId.isBlank()) {
        sessionId = CookieUtils.extractCookie(request.headers(), Cookie.LEGACY_SESSION_ID);
      }
      if (sessionId == null || sessionId.isBlank()) {
        throw new IllegalArgumentException("missing sessionId");
      }

      // 2) Logout 애플리케이션 처리
      LogoutResponse logoutResponse = authApplicationService.logout(sessionId);

      // 3) 응답 payload, headers, cookies 구성
      GatewayHttpResponse response =
          GatewayHttpResponse.noContentWithCreds()
              .withHeader(noStoreHeaders())
              .withCookies(
                  List.of(
                      deleteSessionCookie(logoutResponse),
                      deleteLegacySessionCookie(logoutResponse)));
      return GatewayResponsesV2.toGateway(response);
    } catch (SecurityException e) {
      log.warn("Logout forbidden request: {}", e.getMessage());
      return ApiErrorResponses.forbidden(ErrorCode.FORBIDDEN.getCode(), e.getMessage(), t0);
    } catch (IllegalArgumentException e) {
      log.warn("Logout invalid request: {}", e.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), e.getMessage(), t0);
    } catch (IllegalStateException e) {
      log.error("Logout invalid state", e);
      return ApiErrorResponses.serverError("LOGOUT_INVALID_STATE", safeMessage(e), t0);
    } catch (RuntimeException e) {
      log.error("Logout server error", e);
      return ApiErrorResponses.serverError("LOGOUT_SERVER_ERROR", safeMessage(e), t0);
    }
  }

  private static String safeMessage(RuntimeException e) {
    return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
  }

  private static Map<String, String> noStoreHeaders() {
    return Map.of(
        "Pragma", "no-cache",
        "Cache-Control", "no-store");
  }

  private static String deleteSessionCookie(LogoutResponse response) {
    return CookieUtils.buildCookie(
        Cookie.SESSION_ID,
        "",
        0,
        response.getCookieDomain(),
        true);
  }

  private static String deleteLegacySessionCookie(LogoutResponse response) {
    return CookieUtils.buildCookie(
        Cookie.LEGACY_SESSION_ID,
        "",
        0,
        response.getCookieDomain(),
        true);
  }
}

