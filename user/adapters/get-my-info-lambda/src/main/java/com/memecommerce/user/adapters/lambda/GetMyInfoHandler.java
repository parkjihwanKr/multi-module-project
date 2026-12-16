package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.user.contract.app.GetMyInfoApplicationServiceV1;
import com.memecommerce.user.contract.usecase.response.GetUserResponse;
import com.memecommerce.user.wiring.getmyinfo.GetMyInfoWiring;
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
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      log.info("[GetMyInfo] authentication completed. elapsedMs={}", elapsedMillis(startedAtNanos));
      GetUserResponse userResponse = applicationService().get(sub);
      log.info(
          "[GetMyInfo] application service completed. elapsedMs={}", elapsedMillis(startedAtNanos));
      StandardResponse<GetUserResponse> payload = StandardResponse.ok(userResponse);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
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
    String sub = new ApiGwV2RequestAdapter(event).claim("sub");
    return sub == null || sub.isBlank() ? null : sub.trim();
  }
}
