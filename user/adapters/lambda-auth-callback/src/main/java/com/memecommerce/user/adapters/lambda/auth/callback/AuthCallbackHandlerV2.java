package com.memecommerce.user.adapters.lambda.auth.callback;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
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
  private final AuthCallbackApplicationServiceV1 authApplicationService;

  public AuthCallbackHandlerV2() {
    this(AuthCallbackWiring.applicationService());
  }

  public AuthCallbackHandlerV2(AuthCallbackApplicationServiceV1 authApplicationService) {
    this.authApplicationService = authApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {
    long startNano = System.nanoTime();

    try {
      String functionVersion = context == null ? null : context.getFunctionVersion();
      log.info("lambda qualifier version={}", functionVersion);

      if (event == null) throw new IllegalArgumentException("event is required");

      Map<String, String> queryParams =
          Optional.ofNullable(event.getQueryStringParameters()).orElse(Map.of());
      AuthCallbackRequest request =
          toAuthCallbackRequest(queryParams, functionVersion, startNano);

      AuthCallbackResponse response = authApplicationService.callbackHostUi(request);
      return redirect(response);
    } catch (IllegalArgumentException e) {
      log.warn("AuthCallback invalid request: {}", e.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), e.getMessage(), startNano);
    } catch (IllegalStateException e) {
      log.error("AuthCallback invalid state", e);
      return ApiErrorResponses.serverError(
          "AUTH_INVALID_STATE", e.getMessage(), startNano);
    } catch (BusinessException e) {
      log.warn("AuthCallback business error: code={}, message={}",
          e.getErrorCode(), e.getMessage());
      return ApiErrorResponses.customError(
          e.getStatus(), e.getErrorCode(), e.getMessage(), startNano);
    } catch (RuntimeException e) {
      log.error("AuthCallback server error", e);
      return ApiErrorResponses.serverError(
          "AUTH_SERVER_ERROR", safeMessage(e), startNano);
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
        CookieUtils.buildCookie(
            Cookie.LEGACY_SESSION_ID, "", 0, response.getCookieDomain(), true);

    Map<String, String> headers = new HashMap<>();
    headers.putIfAbsent("Cache-Control", "no-store");
    headers.putIfAbsent("Pragma", "no-cache");

    GatewayHttpResponse redirectResponse =
        GatewayHttpResponse.redirect(response.getRedirectUrl(), Http.REDIRECT_STATUS)
            .withHeader(headers)
            .withCookies(List.of(sessionCookie, deleteLegacyCookie));

    return GatewayResponsesV2.toGateway(redirectResponse);
  }

  private String safeMessage(RuntimeException e) {
    return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
  }

  private AuthCallbackRequest toAuthCallbackRequest(
      Map<String, String> queryParam, String funcVer, long startNano){
    return AuthCallbackRequest.builder()
        .queryParams(queryParam)
        .functionVersion(funcVer)
        .startNano(startNano)
        .build();
  }
}
