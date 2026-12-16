package com.memecommerce.promotion.adapters.lambda.performance;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.contract.app.GetDailyPerformancePromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionPerformanceResponse;
import com.memecommerce.promotion.wiring.performance.PerformancePromotionWiring;
import java.util.Objects;

// Lambda Function Name: get-promotion-performance-adapters
// Route Path: GET /v1/promotions/{id}/performance
public class GetPromotionPerformanceHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final GetDailyPerformancePromotionApplicationServiceV1 applicationService;

  public GetPromotionPerformanceHandler(
      GetDailyPerformancePromotionApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public GetPromotionPerformanceHandler() {
    this(PerformancePromotionWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 1) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      GetPromotionPerformanceResponse response =
          applicationService.getPerformance(PromotionApiConverter.toGetPerformanceRequest(sub, id));
      StandardResponse<GetPromotionPerformanceResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError("SERVER-ERROR", "에러", startedAtNanos);
    }
  }
}
