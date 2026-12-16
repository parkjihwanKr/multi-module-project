package com.memecommerce.commerce.catalog.adatpers.lambda.search;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogSearchServiceV1;
import com.memecommerce.commerce.catalog.wiring.search.CommerceCatalogSearchWiring;
import com.memecommerce.commerce.catalog.api.parser.CatalogSearchQueryParamParser;

/**
 * Route Path: GET /v1/commerce-catalogs/search/recommendations?q=키워드
 *
 * <p>추천 문서의 임베딩을 코사인 기반으로 검색한다. 상품명의 n-gram·자카드 검증은 적용하지 않는다.
 */
public final class SearchRecommendedCommerceCatalogPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final SearchCommerceCatalogHandler delegate;

  public SearchRecommendedCommerceCatalogPageHandler() {
    this(CommerceCatalogSearchWiring.recommendedService());
  }

  public SearchRecommendedCommerceCatalogPageHandler(CommerceCatalogSearchServiceV1 service) {
    this.delegate = new SearchCommerceCatalogHandler(service, CatalogSearchQueryParamParser::toRecommendationCommand);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    return delegate.handleRequest(event, context);
  }
}
