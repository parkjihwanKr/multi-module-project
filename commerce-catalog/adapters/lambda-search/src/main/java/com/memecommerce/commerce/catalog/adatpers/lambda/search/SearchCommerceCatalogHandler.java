package com.memecommerce.commerce.catalog.adatpers.lambda.search;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.commerce.catalog.api.parser.CatalogSearchQueryParamParser;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.commerce.catalog.port.search.usecase.response.SearchCatalogsResponse;
import com.memecommerce.commerce.catalog.wiring.search.CommerceCatalogSearchWiring;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Route Path: GET /v1/commerce-catalogs/search?q=상품명
 *
 * <p>DynamoDB의 정확·부분 이름 후보와 Bedrock의 TITLE 후보를 합쳐 최신 상품 정보를 검증한다.
 * 광고 점수와 이름 관련도로 정렬한 결과를 페이지 단위로 반환한다.
 */
public final class SearchCommerceCatalogHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final Map<String, String> EMPTY_QUERY_PARAMS = Map.of();
  private static final String SERVER_ERROR_MESSAGE = "상품 검색을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.";

  private final CommerceCatalogSearchServiceV1 applicationService;
  private final ProfanityFilter profanityFilter;
  private final Function<Map<String, String>, SearchCatalogsRequest> requestParser;

  public SearchCommerceCatalogHandler() {
    this(CommerceCatalogSearchWiring.service(), ProfanityFilter.defaultFilter());
  }

  public SearchCommerceCatalogHandler(CommerceCatalogSearchServiceV1 applicationService) {
    this(applicationService, ProfanityFilter.defaultFilter());
  }

  public SearchCommerceCatalogHandler(
      CommerceCatalogSearchServiceV1 applicationService, ProfanityFilter profanityFilter) {
    this(applicationService, profanityFilter, CatalogSearchQueryParamParser::toCommand);
  }

  public SearchCommerceCatalogHandler(
      CommerceCatalogSearchServiceV1 applicationService,
      Function<Map<String, String>, SearchCatalogsRequest> requestParser) {
    this(applicationService, ProfanityFilter.defaultFilter(), requestParser);
  }

  private SearchCommerceCatalogHandler(CommerceCatalogSearchServiceV1 applicationService,
      ProfanityFilter profanityFilter, Function<Map<String, String>, SearchCatalogsRequest> requestParser) {
    this.applicationService = Objects.requireNonNull(applicationService, "service");
    this.profanityFilter = Objects.requireNonNull(profanityFilter, "profanityFilter");
    this.requestParser = Objects.requireNonNull(requestParser, "requestParser");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // HTTP 응답의 처리 시간은 파라미터 파싱을 포함해 핸들러 진입 시점부터 측정한다.
    long startedAtNanos = System.nanoTime();

    try {
      // 1) 쿼리 문자열과 금지어를 검사한 뒤 검색 서비스에 전달한다.
      SearchCatalogsRequest request = toRequest(queryParams(event));
      PageResult<SearchCatalogsResponse> result = applicationService.search(request);
      // 2) 결과가 없는 정상 검색도 빈 페이지와 함께 HTTP 200을 반환한다.
      return ApiSuccessResponses.ok(
          StandardResponse.ok(result), startedAtNanos, requestId(context));
    // 3) 도메인 오류와 입력 오류를 HTTP 응답으로 변환한다. 예상 밖 오류에는 공통 메시지를 사용한다.
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), SERVER_ERROR_MESSAGE, startedAtNanos);
    }
  }

  private Map<String, String> queryParams(APIGatewayV2HTTPEvent event) {
    if (event == null || event.getQueryStringParameters() == null) {
      return EMPTY_QUERY_PARAMS;
    }
    return event.getQueryStringParameters();
  }

  private SearchCatalogsRequest toRequest(Map<String, String> queryParams) {
    SearchCatalogsRequest command = requestParser.apply(queryParams);
    validateKeyword(command.getTitle());
    return command;
  }

  private void validateKeyword(String keyword) {
    if (keyword != null && profanityFilter.contains(keyword)) {
      throw new IllegalArgumentException("검색어에 비속어 또는 금지어가 포함되어 있습니다.");
    }
  }

  private String requestId(Context context) {
    return context == null ? null : context.getAwsRequestId();
  }
}
