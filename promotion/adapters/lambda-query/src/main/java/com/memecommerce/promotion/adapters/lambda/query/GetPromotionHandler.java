package com.memecommerce.promotion.adapters.lambda.query;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.promotion.contract.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionResponse;
import com.memecommerce.promotion.wiring.query.PromotionQueryWiring;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : get-promotion-adapters
// Route Path : GET /v1/promotions/{id}
@Slf4j
public class GetPromotionHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final GetPromotionApplicationServiceV1 applicationService;

  public GetPromotionHandler(GetPromotionApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public GetPromotionHandler() {
    this(PromotionQueryWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      GetPromotionResponse response = applicationService.get(id);
      StandardResponse<GetPromotionResponse> payload = StandardResponse.ok(response);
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
      log.error("Get promotion failed.", exception);
      return ApiErrorResponses.serverError("SERVER-ERROR", "에러", startedAtNanos);
    }
  }
}
