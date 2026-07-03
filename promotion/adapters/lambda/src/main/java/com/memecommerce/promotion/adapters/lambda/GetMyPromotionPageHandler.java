package com.memecommerce.promotion.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.port.app.PromotionApplicationServiceV1;
import com.memecommerce.promotion.port.usecase.request.GetMyPromotionPageRequest;
import com.memecommerce.promotion.port.usecase.response.GetMyPromotionResponse;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : get-my-promotion-page-adapters
// Route Path : GET /v1/promotions/my?size=10&status=IN_PROGRESS&displayAt=2026-05-10T00:00:00Z
@Slf4j
public class GetMyPromotionPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final PromotionApplicationServiceV1 promotionApplicationService;

  public GetMyPromotionPageHandler(PromotionApplicationServiceV1 promotionApplicationService) {
    this.promotionApplicationService = promotionApplicationService;
  }

//  public GetMyPromotionPageHandler() {
//    this(PlatformWiring.promotionApplicationService());
//  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 시간 측정
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      // 2) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      // 3) PageRequest 조립
      int size = PageRequest.parseIntOr(
          GatewayRequestParams.queryParamOrEmpty(
              httpRequest, PageQueryParamNames.SIZE), GetMyPromotionPageRequest.DEFAULT_SIZE);
      String cursor = GatewayRequestParams.queryParamOrEmpty(
          httpRequest, PageQueryParamNames.CURSOR);
      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 4) 나의 프로모션 페이지 요청
      PageResult<GetMyPromotionResponse> responsePage
          = promotionApplicationService.getMyPromotionPage(
          PromotionApiConverter.toGetMyPromotionPageRequest(sub, pageRequest));
      StandardResponse<PageResult<GetMyPromotionResponse>> payload
          = StandardResponse.ok(responsePage);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (BusinessException e) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(e.getErrorCode()),
          e.getErrorCode(),
          e.getMessage(),
          t0);
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest(ErrorCode.BAD_REQUEST.getCode(), e.getMessage(), t0);
    } catch (Exception e) {
      log.error("Get my promotion page failed.", e);
      return ApiErrorResponses.serverError("SERVER-ERROR", "서버 오류", t0);
    }
  }

}
