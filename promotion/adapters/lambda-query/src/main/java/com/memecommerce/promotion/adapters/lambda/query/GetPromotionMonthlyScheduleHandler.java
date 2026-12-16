package com.memecommerce.promotion.adapters.lambda.query;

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
import com.memecommerce.promotion.contract.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionMonthlyScheduleResponse;
import com.memecommerce.promotion.wiring.query.PromotionQueryWiring;
import java.util.Objects;

// Lambda Func name : get-promotion-monthly-schedule-adapters
// Route Path : GET /v1/promotions/calendar?type=MAIN_BANNER&month=2026-09&timeZone=Asia/Seoul
public final class GetPromotionMonthlyScheduleHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final GetPromotionApplicationServiceV1 applicationService;

  public GetPromotionMonthlyScheduleHandler(GetPromotionApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public GetPromotionMonthlyScheduleHandler() {
    this(PromotionQueryWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);
      }
      String type = GatewayRequestParams.requireQueryParam(httpRequest, "type");
      String month = GatewayRequestParams.requireQueryParam(httpRequest, "month");
      String timeZone = GatewayRequestParams.requireQueryParam(httpRequest, "timeZone");
      GetPromotionMonthlyScheduleResponse response =
          applicationService.getMonthlySchedule(
              PromotionApiConverter.toGetPromotionMonthlyScheduleRequest(
                  sub, type, month, timeZone));
      return ApiSuccessResponses.ok(
          StandardResponse.ok(response),
          startedAtNanos,
          (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError("SERVER-ERROR", "서버 에러", startedAtNanos);
    }
  }
}
