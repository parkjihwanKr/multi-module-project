package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;
import com.memecommerce.common.web.jwt.CookieUtils;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.GatewayResponsesV2;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.user.adapters.lambda.bootstrap.AuthWarmupBootstrap;
import com.memecommerce.user.api.converter.UserApiConverter;
import com.memecommerce.user.port.app.AuthApplicationServiceV1;
import com.memecommerce.user.port.usecase.general.exception.AuthCallbackForbiddenException;
import com.memecommerce.user.port.usecase.general.request.AuthCallbackRequest;
import com.memecommerce.user.port.usecase.general.response.AuthCallbackResponse;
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
public class AuthCallbackHandlerV2
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final int REDIRECT_STATUS = 302;
  private static final String SESSION_ID_COOKIE = "sessionId";

  private final AuthApplicationServiceV1 authApplicationService;

  public AuthCallbackHandlerV2(AuthApplicationServiceV1 authApplicationService){
    this.authApplicationService = authApplicationService;
  }

  public AuthCallbackHandlerV2(){
    this(Objects.requireNonNull(PlatformWiring.authApplicationService()));
  }

  static {
    AuthWarmupBootstrap.warmupIfNeeded();
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startNano = System.nanoTime();

    try {
      String functionVersion = context == null ? null : context.getFunctionVersion();
      log.info("lambda qualifier version={}", functionVersion);

      // 1) 콜백 쿼리 파라미터 파싱
      if (event == null) throw new IllegalArgumentException("event is required");

      Map<String, String> queryParams =
          Optional.ofNullable(event.getQueryStringParameters()).orElse(Map.of());
      AuthCallbackRequest request =
          UserApiConverter.toAuthCallbackRequest(
              queryParams, functionVersion, startNano);

      // 2) Hosted UI 콜백 처리
      AuthCallbackResponse response = authApplicationService.callbackHostUi(request);

      // 3) 콜백 성공 결과를 리다이렉트 응답으로 변환
      return redirect(response);
    } catch (AuthCallbackForbiddenException e) {
      log.warn("AuthCallback application error: {}", e.getMessage());
      return ApiErrorResponses.forbidden("AUTH_CALLBACK_FORBIDDEN", e.getMessage(), startNano);
    } catch (IllegalArgumentException e) {
      log.warn("AuthCallback invalid request: {}", e.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), e.getMessage(), startNano);
    } catch (IllegalStateException e) {
      log.error("AuthCallback invalid state", e);
      return ApiErrorResponses.serverError(
          "AUTH_INVALID_STATE", e.getMessage(), startNano);
    } catch (RuntimeException e) {
      log.error("AuthCallback server error", e);
      return ApiErrorResponses.serverError(
          "AUTH_SERVER_ERROR", safeMessage(e), startNano);
    }
  }

  private APIGatewayV2HTTPResponse redirect(AuthCallbackResponse response) {
    String setCookie =
        CookieUtils.buildCookie(
            SESSION_ID_COOKIE,
            response.getSessionId(),
            response.getRefreshTtlSec(),
            response.getCookieDomain(),
            true);

    Map<String, String> headers = new HashMap<>();
    headers.putIfAbsent("Cache-Control", "no-store");
    headers.putIfAbsent("Pragma", "no-cache");

    GatewayHttpResponse redirectResponse =
        GatewayHttpResponse.redirect(response.getRedirectUrl(), REDIRECT_STATUS)
            .withHeader(headers)
            .withCookies(List.of(setCookie));

    return GatewayResponsesV2.toGateway(redirectResponse);
  }

  private String safeMessage(RuntimeException e) {
    return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
  }
}

