package com.memecommerce.commerce.catalog.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.commerce.catalog.api.converter.CommerceCatalogApiConverter;
import com.memecommerce.commerce.catalog.api.parser.CatalogSearchQueryParamParser;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.request.SearchCatalogsRequest;
import com.memecommerce.commerce.catalog.port.usecase.response.SearchCatalogsResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Map;

/**
 * Route Path: GET /v1/commerce-catalogs/search
 *
 * 예시:
 * - GET /v1/commerce-catalogs/search?title=dddd
 * - GET /v1/commerce-catalogs/search?title=dddd&category=EMOJI
 * - GET /v1/commerce-catalogs/search?title=dddd&category=EMOJI&tags=CUTE,FUNNY
 * - GET /v1/commerce-catalogs/search?title=dddd&category=EMOJI&tags=CUTE,FUNNY&minPrice=1000&maxPrice=30000
 *
 * Lambda Function Name: "search-commerce-catalog-adapters"
 */
public final class SearchCommerceCatalogHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final CommerceCatalogApplicationServiceV1 applicationService;

  public SearchCommerceCatalogHandler(){
    this(PlatformWiring.catalogApplicationService());
  }

  public SearchCommerceCatalogHandler(CommerceCatalogApplicationServiceV1 applicationService){
    this.applicationService = applicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();

    try {
      // 1) QueryString 파라미터 추출
      Map<String, String> queryParams = event.getQueryStringParameters();

      // 2) QueryString 파라미터를 App 계층 요청 객체로 변환
      SearchCatalogsRequest request =
          CommerceCatalogApiConverter.toSearchRequest(
              CatalogSearchQueryParamParser.parse(queryParams));

      // 3) 상품 검색
      PageResult<SearchCatalogsResponse> response = applicationService.search(request);

      // 4) 성공 응답 반환
      StandardResponse<PageResult<SearchCatalogsResponse>> payload =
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
