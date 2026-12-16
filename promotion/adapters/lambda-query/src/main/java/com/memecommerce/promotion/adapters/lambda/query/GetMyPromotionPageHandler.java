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
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.contract.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.GetMyPromotionPageRequest;
import com.memecommerce.promotion.contract.usecase.response.GetMyPromotionResponse;
import com.memecommerce.promotion.wiring.query.PromotionQueryWiring;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : get-my-promotion-page-adapters
// Route Path : GET /v1/promotions/my?size=20&status=<status>&cursor=<cursor>
@Slf4j
public class GetMyPromotionPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final GetPromotionApplicationServiceV1 applicationService;

  public GetMyPromotionPageHandler(GetPromotionApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public GetMyPromotionPageHandler() {
    this(PromotionQueryWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 시간 측정
    long startedAtNanos = System.nanoTime();
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 2) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      // 3) PageRequest 조립
      int size =
          PageRequest.parseIntOrClamp(
              GatewayRequestParams.queryParamOrEmpty(httpRequest, PageQueryParamNames.SIZE),
              GetMyPromotionPageRequest.DEFAULT_SIZE,
              1,
              GetMyPromotionPageRequest.MAX_SIZE);
      String cursor =
          GatewayRequestParams.queryParamOrEmpty(httpRequest, PageQueryParamNames.CURSOR);
      String status =
          GatewayRequestParams.queryParamOrEmpty(httpRequest, PageQueryParamNames.STATUS);
      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 4) 나의 프로모션 페이지 요청
      PageResult<GetMyPromotionResponse> responsePage =
          applicationService.getMyPromotionPage(
              PromotionApiConverter.toGetMyPromotionPageRequest(sub, pageRequest, status));
      StandardResponse<PageResult<GetMyPromotionResponse>> payload =
          StandardResponse.ok(responsePage);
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
      log.error("Get my promotion page failed.", exception);
      return ApiErrorResponses.serverError("SERVER-ERROR", "서버 오류", startedAtNanos);
    }
  }
}
