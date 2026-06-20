package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;
import com.memecommerce.common.web.jwt.CookieUtils;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.response.WebResponses;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.GatewayResponsesV2;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.user.api.converter.UserApiConverter;
import com.memecommerce.user.port.app.AuthApplicationServiceV1;
import com.memecommerce.user.port.usecase.general.exception.RefreshForbiddenException;
import com.memecommerce.user.port.usecase.general.request.RefreshRequest;
import com.memecommerce.user.port.usecase.general.response.RefreshResponse;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

@Slf4j
/*
 * Lambda name : refresh-adapters-${DeployEnv}
 * Route Path  : POST /v1/auth/refresh
 */
public class RefreshHandlerV2
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final String SESSION_ID = "__Host-sessionId";
  private static final String LEGACY_SESSION_ID = "sessionId";
  private static final AuthApplicationServiceV1 authApplicationService =
      PlatformWiring.authApplicationService();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();

    try {
      var request = new ApiGwV2RequestAdapter(event);

      // 1) cookies 안의 SessionId를 추출
      String sessionId = CookieUtils.getCookie(event.getCookies(), SESSION_ID);

      // 2) cookies 안의 SessionId 검증
      if (sessionId == null || sessionId.isBlank())
        sessionId = CookieUtils.extractCookie(request.headers(), SESSION_ID);
      if (sessionId == null || sessionId.isBlank())
        sessionId = CookieUtils.getCookie(event.getCookies(), LEGACY_SESSION_ID);
      if (sessionId == null || sessionId.isBlank())
        sessionId = CookieUtils.extractCookie(request.headers(), LEGACY_SESSION_ID);

      // 3) Cookie Refresh 요청
      RefreshRequest refreshRequest = UserApiConverter.toRefreshRequest(sessionId);

      // 4) Refresh 애플리케이션 처리
      RefreshResponse refreshResponse = authApplicationService.refresh(refreshRequest);

      // 5) 응답 payload, headers, cookies 구성
      StandardResponse<RefreshResponse> payload = StandardResponse.ok(refreshResponse);
      GatewayHttpResponse response =
          WebResponses.ok(payload, t0, requestId(context))
              .withHeader(noStoreHeaders())
              .withCookies(
                  List.of(
                      refreshSessionCookie(refreshResponse),
                      deleteLegacySessionCookie(refreshResponse)));
      return GatewayResponsesV2.toGateway(response);
    } catch (IllegalArgumentException e) {
      log.warn("RefreshHandler invalid request : {}", e.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), e.getMessage(), t0);
    } catch (RefreshForbiddenException e) {
      log.warn("RefreshHandler forbidden : {}", e.getMessage());
      return ApiErrorResponses.forbidden(
          "REFRESH_FORBIDDEN", e.getMessage(), t0);
    } catch (IllegalStateException e) {
      log.error("RefreshHandler invalid state", e);
      return ApiErrorResponses.serverError(
          "REFRESH_INVALID_STATE", safeMessage(e), t0);
    } catch (RuntimeException e) {
      log.error("RefreshHandler error", e);
      return ApiErrorResponses.serverError(
          "REFRESH_SERVER_ERROR", safeMessage(e), t0);
    }
  }

  private static String requestId(Context context) {
    return context == null ? null : context.getAwsRequestId();
  }

  private static String safeMessage(RuntimeException e) {
    return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
  }

  private static Map<String, String> noStoreHeaders() {
    return Map.of(
        "Pragma", "no-cache",
        "Cache-Control", "no-store");
  }

  private static String refreshSessionCookie(RefreshResponse response) {
    return CookieUtils.buildCookie(
        SESSION_ID,
        response.getSessionId(),
        response.getRefreshTtlSec(),
        response.getCookieDomain(),
        true);
  }

  private static String deleteLegacySessionCookie(RefreshResponse response) {
    return CookieUtils.buildCookie(
        LEGACY_SESSION_ID,
        "",
        0,
        response.getCookieDomain(),
        true);
  }
}

