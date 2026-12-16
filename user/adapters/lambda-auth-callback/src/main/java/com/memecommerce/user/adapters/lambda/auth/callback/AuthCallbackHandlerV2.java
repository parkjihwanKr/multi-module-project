package com.memecommerce.user.adapters.lambda.auth.callback;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.auth.CookieUtils;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.GatewayHttpResponse;
import com.memecommerce.platform.lambda.http.response.GatewayResponsesV2;
import com.memecommerce.user.adapters.lambda.auth.callback.constants.AuthLambdaConstants.Cookie;
import com.memecommerce.user.adapters.lambda.auth.callback.constants.AuthLambdaConstants.Http;
import com.memecommerce.user.auth.contract.app.AuthCallbackApplicationServiceV1;
import com.memecommerce.user.auth.contract.usecase.request.AuthCallbackRequest;
import com.memecommerce.user.auth.contract.usecase.response.AuthCallbackResponse;
import com.memecommerce.user.wiring.auth.callback.AuthCallbackWiring;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;

@Slf4j
/*
 * Lambda name : auth-callback-adapters-${DeployEnv}
 * Route Path  : GET /v1/auth/callback
 */
// 테스트 3
public class AuthCallbackHandlerV2
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final AuthCallbackApplicationServiceV1 applicationService;

  public AuthCallbackHandlerV2() {
    this(AuthCallbackWiring.applicationService());
  }

  public AuthCallbackHandlerV2(AuthCallbackApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();

    try {
      String functionVersion = context == null ? null : context.getFunctionVersion();
      log.info("lambda qualifier version={}", functionVersion);

      if (event == null) throw new IllegalArgumentException("event is required");

      Map<String, String> queryParams =
          Optional.ofNullable(event.getQueryStringParameters()).orElse(Map.of());
      AuthCallbackRequest request =
          toAuthCallbackRequest(queryParams, functionVersion, startedAtNanos);

      AuthCallbackResponse response = applicationService.callbackHostUi(request);
      return redirect(response);
    } catch (BusinessException exception) {
      log.warn(
          "AuthCallback business error: code={}, message={}",
          exception.getErrorCode(),
          exception.getMessage());
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      log.warn("AuthCallback invalid request: {}", exception.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error("AuthCallback server error", exception);
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }

  private APIGatewayV2HTTPResponse redirect(AuthCallbackResponse response) {
    String sessionCookie =
        CookieUtils.buildCookie(
            Cookie.SESSION_ID,
            response.getSessionId(),
            response.getRefreshTtlSec(),
            response.getCookieDomain(),
            true);
    String deleteLegacyCookie =
        CookieUtils.buildCookie(Cookie.LEGACY_SESSION_ID, "", 0, response.getCookieDomain(), true);

    Map<String, String> headers = new HashMap<>();
    headers.putIfAbsent("Cache-Control", "no-store");
    headers.putIfAbsent("Pragma", "no-cache");

    GatewayHttpResponse redirectResponse =
        GatewayHttpResponse.redirect(response.getRedirectUrl(), Http.REDIRECT_STATUS)
            .withHeader(headers)
            .withCookies(List.of(sessionCookie, deleteLegacyCookie));

    return GatewayResponsesV2.toGateway(redirectResponse);
  }

  private AuthCallbackRequest toAuthCallbackRequest(
      Map<String, String> queryParam, String funcVer, long startedAtNanos) {
    return AuthCallbackRequest.builder()
        .queryParams(queryParam)
        .functionVersion(funcVer)
        .startNano(startedAtNanos)
        .build();
  }
}
