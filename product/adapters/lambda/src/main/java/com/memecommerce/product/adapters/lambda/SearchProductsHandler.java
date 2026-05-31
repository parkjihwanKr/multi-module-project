package com.memecommerce.product.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.parser.ProductSearchQueryParamParser;
import com.memecommerce.product.port.app.ProductApplicationServiceV1;
import com.memecommerce.product.port.usecase.request.SearchProductsRequest;
import com.memecommerce.product.port.usecase.response.SearchProductsResponse;
import java.util.Map;

/**
 * Route Path: GET /v1/products/search
 *
 * 예시:
 * - GET /v1/products/search?title=dddd
 * - GET /v1/products/search?title=dddd&category=EMOJI
 * - GET /v1/products/search?title=dddd&category=EMOJI&tags=CUTE,FUNNY
 * - GET /v1/products/search?title=dddd&category=EMOJI&tags=CUTE,FUNNY&minPrice=1000&maxPrice=30000
 *
 * Lambda Function Name: "search-products-adapters"
 */
public final class SearchProductsHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final ProductApplicationServiceV1 productSearchApplicationService;

  public SearchProductsHandler(){
    this(PlatformWiring.productApplicationService());
  }

  public SearchProductsHandler(
      ProductApplicationServiceV1 productSearchApplicationService) {
    this.productSearchApplicationService = productSearchApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();

    try {
      // 1) QueryString 파라미터 추출
      Map<String, String> queryParams = event.getQueryStringParameters();

      // 2) QueryString 파라미터를 App 계층 요청 객체로 변환
      SearchProductsRequest request =
          ProductApiConverter.toSearchRequest(
              ProductSearchQueryParamParser.parse(queryParams));

      // 3) 상품 검색
      PageResult<SearchProductsResponse> response =
          productSearchApplicationService.search(request);

      // 4) 성공 응답 반환
      StandardResponse<PageResult<SearchProductsResponse>> payload =
          StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (BusinessException be) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(be.getErrorCode()),
          be.getErrorCode(),
          be.getMessage(),
          t0
      );
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(),
          iae.getMessage(),
          t0
      );
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(),
          "SERVER-ERROR",
          t0
      );
    }
  }
}