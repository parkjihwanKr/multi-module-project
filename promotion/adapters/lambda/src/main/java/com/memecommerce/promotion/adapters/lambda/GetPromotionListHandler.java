package com.memecommerce.promotion.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.promotion.port.app.PromotionApplicationServiceV1;
import com.memecommerce.promotion.port.usecase.request.GetPromotionListRequest;
import com.memecommerce.promotion.port.usecase.response.GetPromotionListResponse;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : get-promotion-list-adapters
// Route Path : GET /v1/promotions?size=10&status=ACTIVE&displayAt=2026-05-10T00:00:00Z
@Slf4j
public class GetPromotionListHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final PromotionApplicationServiceV1 promotionApplicationService;

  public GetPromotionListHandler(
      PromotionApplicationServiceV1 promotionApplicationService){
    this.promotionApplicationService = promotionApplicationService;
  }
  public GetPromotionListHandler(){
    this(PlatformWiring.promotionApplicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){

    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);
    try {
      GetPromotionListResponse response = promotionApplicationService.getPromotionList(
          toGetPromotionListRequest(httpRequest));
      StandardResponse<GetPromotionListResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest(ErrorCode.BAD_REQUEST.getCode(), e.getMessage(), t0);
    }catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER-ERROR", "?占쎈윭", t0);
    }
  }

  private static GetPromotionListRequest toGetPromotionListRequest(ApiGwV2RequestAdapter request) {
    return GetPromotionListRequest.of(
        parseInteger(GatewayRequestParams.queryParamOrEmpty(request, "size")),
        GatewayRequestParams.queryParamOrEmpty(request, "productId"),
        GatewayRequestParams.queryParamOrEmpty(request, "type"),
        GatewayRequestParams.queryParamOrEmpty(request, "status"),
        parseInstant(GatewayRequestParams.queryParamOrEmpty(request, "displayAt")));
  }

  private static Integer parseInteger(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return Integer.parseInt(value);
  }

  private static Instant parseInstant(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return Instant.parse(value);
  }
}

