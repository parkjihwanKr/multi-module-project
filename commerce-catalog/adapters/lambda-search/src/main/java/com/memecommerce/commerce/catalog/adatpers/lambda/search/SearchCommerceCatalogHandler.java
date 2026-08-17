package com.memecommerce.commerce.catalog.adatpers.lambda.search;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.commerce.catalog.api.parser.CatalogSearchQueryParamParser;
import com.memecommerce.commerce.catalog.api.query.SearchCatalogQueryParams;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.usecase.command.SearchCatalogsCommand;
import com.memecommerce.commerce.catalog.port.search.usecase.response.SearchCatalogsResponse;
import com.memecommerce.commerce.catalog.wiring.search.CommerceCatalogSearchWiring;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Route Path: GET /v1/commerce-catalogs/search?q="ddd" */
public final class SearchCommerceCatalogHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final Map<String, String> EMPTY_QUERY_PARAMS = Map.of();
  private static final String SERVER_ERROR_MESSAGE = "SERVER-ERROR";

  private final CommerceCatalogSearchServiceV1 service;
  private final ProfanityFilter profanityFilter;

  public SearchCommerceCatalogHandler() {
    this(CommerceCatalogSearchWiring.service(), ProfanityFilter.defaultFilter());
  }

  public SearchCommerceCatalogHandler(CommerceCatalogSearchServiceV1 service) {
    this(service, ProfanityFilter.defaultFilter());
  }

  public SearchCommerceCatalogHandler(
      CommerceCatalogSearchServiceV1 service, ProfanityFilter profanityFilter) {
    this.service = Objects.requireNonNull(service, "service");
    this.profanityFilter = Objects.requireNonNull(profanityFilter, "profanityFilter");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();

    try {
      SearchCatalogsCommand command = toCommand(queryParams(event));
      PageResult<SearchCatalogsResponse> result = service.search(command);
      return ApiSuccessResponses.ok(StandardResponse.ok(result), startedAtNanos, requestId(context));
    } catch (BusinessException exception) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(exception.getErrorCode()),
          exception.getErrorCode(),
          exception.getMessage(),
          startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(),
          exception.getMessage(),
          startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(),
          SERVER_ERROR_MESSAGE,
          startedAtNanos);
    }
  }

  private Map<String, String> queryParams(APIGatewayV2HTTPEvent event) {
    if (event == null || event.getQueryStringParameters() == null) {
      return EMPTY_QUERY_PARAMS;
    }
    return event.getQueryStringParameters();
  }

  private SearchCatalogsCommand toCommand(Map<String, String> queryParams) {
    SearchCatalogQueryParams params = CatalogSearchQueryParamParser.parse(queryParams);
    validateKeyword(params.getTitle());
    return SearchCatalogsCommand.of(
        params.getTitle(),
        params.getSourceType(),
        params.getCategory(),
        toCatalogTags(params.getTags()),
        params.getMinPrice(),
        params.getMaxPrice(),
        params.getSort(),
        params.getLimit(),
        params.getNextToken());
  }

  private void validateKeyword(String keyword) {
    if (keyword != null && profanityFilter.contains(keyword)) {
      throw new IllegalArgumentException("검색어에 비속어 또는 금지어가 포함되어 있습니다.");
    }
  }

  private List<CatalogTag> toCatalogTags(List<String> tagCodes) {
    if (tagCodes == null || tagCodes.isEmpty()) {
      return List.of();
    }

    List<CatalogTag> tags = new ArrayList<>(tagCodes.size());
    for (String tagCode : tagCodes) {
      tags.add(CatalogTag.fromCode(tagCode));
    }
    return tags;
  }

  private String requestId(Context context) {
    return context == null ? null : context.getAwsRequestId();
  }
}
