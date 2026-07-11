package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent.RequestContext;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent.RequestContext.Authorizer;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent.RequestContext.Authorizer.JWT;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.user.contract.app.GetMyInfoApplicationServiceV1;
import com.memecommerce.user.contract.usecase.response.GetUserResponse;
import com.memecommerce.user.wiring.getmyinfo.GetMyInfoWiring;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda name : get-my-info-adapters-${DeployEnv}
 * Route Path  : GET /v1/users/me
 */
// 테스트 1
@Slf4j
public class GetMyInfoHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private volatile GetMyInfoApplicationServiceV1 applicationService;

  public GetMyInfoHandler() {
    this(GetMyInfoWiring.applicationService());
  }

  public GetMyInfoHandler(GetMyInfoApplicationServiceV1 applicationService) {
    this.applicationService = applicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      String sub = extractSub(event);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), startedAtNanos);

      log.info("[GetMyInfo] authentication completed. elapsedMs={}",
          elapsedMillis(startedAtNanos));
      GetUserResponse userResponse = applicationService().get(sub);
      log.info("[GetMyInfo] application service completed. elapsedMs={}",
          elapsedMillis(startedAtNanos));
      StandardResponse<GetUserResponse> payload = StandardResponse.ok(userResponse);
      return ApiSuccessResponses.ok(payload, startedAtNanos, context.getAwsRequestId());
    } catch (BusinessException be){
      return ApiErrorResponses.customError(
          be.getStatus(),
          be.getErrorCode(), be.getMessage(), startedAtNanos);
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", e.getMessage(), startedAtNanos);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), startedAtNanos);
    }
  }

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000;
  }

  private GetMyInfoApplicationServiceV1 applicationService() {
    GetMyInfoApplicationServiceV1 local = applicationService;
    if (local != null) {
      return local;
    }
    synchronized (this) {
      if (applicationService == null) {
        applicationService = GetMyInfoWiring.applicationService();
      }
      return applicationService;
    }
  }

  private static String extractSub(APIGatewayV2HTTPEvent event) {
    if (event == null) {
      return null;
    }
    RequestContext context = event.getRequestContext();
    if (context == null) {
      return null;
    }
    Authorizer authorizer = context.getAuthorizer();
    if (authorizer == null) {
      return null;
    }
    JWT jwt = authorizer.getJwt();
    if (jwt == null || jwt.getClaims() == null) {
      return null;
    }
    Map<String, String> claims = jwt.getClaims();
    String sub = claims.get("sub");
    return sub == null || sub.isBlank() ? null : sub.trim();
  }
}
