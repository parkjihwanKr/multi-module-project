package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.response.GatewayResponsesV2;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.user.api.converter.UserApiConverter;
import com.memecommerce.user.port.app.AuthApplicationServiceV1;
import com.memecommerce.user.port.usecase.general.request.AuthCallbackRequest;
import com.memecommerce.user.port.usecase.general.response.AuthCallbackResponse;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.http.HttpStatusCode;

@Slf4j
public class AuthCallbackHandlerV2 implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final AuthApplicationServiceV1 authApplicationService = PlatformWiring.authApplicationService();

  static {
    try {
      authApplicationService.warmup();
    }catch (Exception e) {
      log.error("error : "+e.getMessage());
    }
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startNano = System.nanoTime();
    log.info("lambda qualifier version={}", context.getFunctionVersion());

    try {
      Map<String, String> qp = Optional.ofNullable(event.getQueryStringParameters()).orElse(Map.of());

      AuthCallbackRequest authCallbackRequest
          = UserApiConverter.toAuthCallbackRequest(qp, context.getFunctionVersion(), startNano);

      AuthCallbackResponse response = authApplicationService.callbackHostUi(authCallbackRequest);
      setResp(response);
      StandardResponse<AuthCallbackResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, startNano, context.getAwsRequestId());
    } catch (RuntimeException de) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), de.getMessage(), startNano);
    } catch (Exception e) {
      log.error("AuthCallback error", e);
      String msg = (e.getMessage() != null) ? e.getMessage() : e.getClass().getSimpleName();
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(HttpStatusCode.BAD_REQUEST, "AUTH-ERROR", msg)
      );
    }
  }

  private void setResp(AuthCallbackResponse resp){
    switch (resp.getOutcome().getCode()) {
      case "FORBIDDEN" -> throw new RuntimeException("Forbidden");
      case "BAD_REQUEST" -> throw new RuntimeException("Bad Request");
      case "REDIRECT" -> {
        break;
      }
      default -> throw new RuntimeException("존재하지 않는 Http 상태입니다.");
    }
  }
}