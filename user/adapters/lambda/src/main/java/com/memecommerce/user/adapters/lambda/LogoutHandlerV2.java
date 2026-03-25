package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.jwt.CookieUtils;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.response.GatewayResponsesV2;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.user.api.utils.AuthConstants;
import com.memecommerce.user.port.app.AuthApplicationServiceV1;
import com.memecommerce.user.port.usecase.general.response.LogoutResponse;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class LogoutHandlerV2
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final AuthApplicationServiceV1 authApplicationService =
      PlatformWiring.authApplicationService();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startNano = System.nanoTime();
    log.info("lambda qualifier version={}", context.getFunctionVersion());

    try {
      Map<String, String> cookies = CookieUtils.parseCookies(
          event.getCookies(),
          "sessionId"
          //CookieUtils.headerCookie(event)
      );

      String sessionId = cookies.get(AuthConstants.SESSION_ID);
      LogoutResponse response = authApplicationService.logout(sessionId);

      StandardResponse<LogoutResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, startNano, context.getAwsRequestId());

    } catch (RuntimeException e) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(),
          e.getMessage(),
          startNano
      );

    } catch (Exception e) {
      log.error("Logout error", e);
      String msg = (e.getMessage() != null) ? e.getMessage() : e.getClass().getSimpleName();
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(400, "LOGOUT-ERROR", msg)
      );
    }
  }
}