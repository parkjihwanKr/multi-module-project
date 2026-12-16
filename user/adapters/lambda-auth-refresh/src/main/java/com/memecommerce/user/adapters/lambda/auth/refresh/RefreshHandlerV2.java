package com.memecommerce.user.adapters.lambda.auth.refresh;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.auth.CookieUtils;
import com.memecommerce.platform.lambda.http.auth.OriginValidator;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.GatewayHttpResponse;
import com.memecommerce.platform.lambda.http.response.GatewayResponsesV2;
import com.memecommerce.platform.lambda.http.response.WebResponses;
import com.memecommerce.user.adapters.lambda.auth.refresh.constants.AuthLambdaConstants.Cookie;
import com.memecommerce.user.auth.contract.app.AuthRefreshApplicationServiceV1;
import com.memecommerce.user.auth.contract.usecase.response.RefreshResponse;
import com.memecommerce.user.wiring.auth.refresh.AuthRefreshWiring;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@Slf4j
/*
 * Lambda name : refresh-adapters-${DeployEnv}
 * Route Path  : POST /v1/auth/refresh
 */
// 테스트 2
public class RefreshHandlerV2
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final AuthRefreshApplicationServiceV1 applicationService;

  public RefreshHandlerV2() {
    this(AuthRefreshWiring.applicationService());
  }

  public RefreshHandlerV2(AuthRefreshApplicationServiceV1 applicationService) {
    this.applicationService =
        Objects.requireNonNull(applicationService, "applicationService must not be null");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();

    try {
      var request = new ApiGwV2RequestAdapter(event);

      // 1) 쿠키를 사용하는 요청의 출처를 검증
      OriginValidator.requireAllowedOrigin(request.headers(), System.getenv("CORS_ORIGIN"));

      // 2) cookies 안의 SessionId를 추출
      String sessionId = CookieUtils.getCookie(event.getCookies(), Cookie.SESSION_ID);

      // 3) cookies 안의 SessionId 검증
      if (sessionId == null || sessionId.isBlank())
        sessionId = CookieUtils.extractCookie(request.headers(), Cookie.SESSION_ID);
      if (sessionId == null || sessionId.isBlank())
        sessionId = CookieUtils.getCookie(event.getCookies(), Cookie.LEGACY_SESSION_ID);
      if (sessionId == null || sessionId.isBlank())
        sessionId = CookieUtils.extractCookie(request.headers(), Cookie.LEGACY_SESSION_ID);

      // 4) Refresh 애플리케이션 처리
      RefreshResponse refreshResponse = applicationService.refresh(sessionId);

      // 5) 응답 payload, headers, cookies 구성
      StandardResponse<RefreshResponse> payload = StandardResponse.ok(refreshResponse);
      GatewayHttpResponse response =
          WebResponses.ok(payload, startedAtNanos, requestId(context))
              .withHeader(noStoreHeaders())
              .withCookies(
                  List.of(
                      refreshSessionCookie(refreshResponse),
                      deleteLegacySessionCookie(refreshResponse)));
      return GatewayResponsesV2.toGateway(response);
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (GlobalCustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (SecurityException exception) {
      log.warn("RefreshHandler forbidden request: {}", exception.getMessage());
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), exception.getMessage(), startedAtNanos);
    } catch (IllegalArgumentException exception) {
      log.warn("RefreshHandler invalid request : {}", exception.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error("RefreshHandler error", exception);
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }

  private static String requestId(Context context) {
    return context == null ? null : context.getAwsRequestId();
  }

  private static Map<String, String> noStoreHeaders() {
    return Map.of(
        "Pragma", "no-cache",
        "Cache-Control", "no-store");
  }

  private static String refreshSessionCookie(RefreshResponse response) {
    return CookieUtils.buildCookie(
        Cookie.SESSION_ID,
        response.getSessionId(),
        response.getRefreshTtlSec(),
        response.getCookieDomain(),
        true);
  }

  private static String deleteLegacySessionCookie(RefreshResponse response) {
    return CookieUtils.buildCookie(
        Cookie.LEGACY_SESSION_ID, "", 0, response.getCookieDomain(), true);
  }
}
