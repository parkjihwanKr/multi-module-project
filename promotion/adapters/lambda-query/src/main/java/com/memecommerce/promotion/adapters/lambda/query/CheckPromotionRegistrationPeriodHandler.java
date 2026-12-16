package com.memecommerce.promotion.adapters.lambda.query;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.contract.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionRegistrationPeriodResponse;
import com.memecommerce.promotion.wiring.query.PromotionQueryWiring;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : check-promotion-registration-period-adapters
// Route Path : GET
// /v1/promotions/period?type=MAIN_BANNER&startAt=2026-06-01T00:00:00+09:00&endAt=2026-06-07T23:59:00+09:00
@Slf4j
public class CheckPromotionRegistrationPeriodHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final GetPromotionApplicationServiceV1 applicationService;

  public CheckPromotionRegistrationPeriodHandler(
      GetPromotionApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public CheckPromotionRegistrationPeriodHandler() {
    this(PromotionQueryWiring.applicationService());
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

      String type = GatewayRequestParams.requireQueryParam(httpRequest, "type");
      String startAt = GatewayRequestParams.requireQueryParam(httpRequest, "startAt");
      String endAt = GatewayRequestParams.requireQueryParam(httpRequest, "endAt");
      String timeZone = GatewayRequestParams.requireQueryParam(httpRequest, "timeZone");

      GetPromotionRegistrationPeriodResponse response =
          applicationService.getRegistrationPeriod(
              PromotionApiConverter.toGetPromotionRegistrationPeriodRequest(
                  sub, type, startAt, endAt, timeZone));
      StandardResponse<GetPromotionRegistrationPeriodResponse> payload =
          StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError("SERVER-ERROR", "서버 에러", startedAtNanos);
    }
  }
}
