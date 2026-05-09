package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;
import com.memecommerce.common.web.jwt.CookieUtils;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.response.WebResponses;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.GatewayResponsesV2;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.user.adapters.lambda.bootstrap.AuthWarmupBootstrap;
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

  private static final String SESSION_ID = "sessionId";
  private static final AuthApplicationServiceV1 authApplicationService =
      PlatformWiring.authApplicationService();

  static {
    AuthWarmupBootstrap.warmupIfNeeded();
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();

    try {
      // 1) 세션 쿠키 추출 및 요청 구성
      if (event == null) {
        throw new IllegalArgumentException("event is required");
      }
      var request = new ApiGwV2RequestAdapter(event);
      String sessionId =
          CookieUtils.parseCookies(event.getCookies(), SESSION_ID).get(SESSION_ID);
      if (sessionId == null || sessionId.isBlank()) {
        sessionId = CookieUtils.extractCookie(request.headers(), SESSION_ID);
      }
      if (sessionId == null || sessionId.isBlank()) {
        throw new IllegalArgumentException("missing sessionId");
      }
      RefreshRequest refreshRequest = UserApiConverter.toRefreshRequest(sessionId);

      // 2) Refresh 애플리케이션 처리
      RefreshResponse refreshResponse = authApplicationService.refresh(refreshRequest);

      // 3) 응답 payload, headers, cookies 구성
      StandardResponse<RefreshResponse> payload = StandardResponse.ok(refreshResponse);
      GatewayHttpResponse response =
          WebResponses.ok(payload, t0, requestId(context))
              .withHeader(noStoreHeaders())
              .withCookies(List.of(refreshSessionCookie(refreshResponse)));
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
}
