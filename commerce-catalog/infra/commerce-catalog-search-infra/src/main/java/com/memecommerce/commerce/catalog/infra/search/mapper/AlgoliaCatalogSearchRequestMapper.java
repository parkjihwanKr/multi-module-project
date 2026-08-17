package com.memecommerce.commerce.catalog.infra.search.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.commerce.catalog.infra.search.ddb.constants.CommerceCatalogSearchDdbExpressions;
import com.memecommerce.commerce.catalog.infra.search.doc.CatalogSearchPageSupport;
import com.memecommerce.commerce.catalog.port.search.usecase.command.SearchCatalogsCommand;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class AlgoliaCatalogSearchRequestMapper {

  private static final String ALGOLIA_APPLICATION_ID_HEADER = "X-Algolia-Application-Id";
  private static final String ALGOLIA_API_KEY_HEADER = "X-Algolia-API-Key";
  private static final String CONTENT_TYPE_HEADER = "Content-Type";
  private static final String APPLICATION_JSON = "application/json";

  private final ObjectMapper objectMapper;
  private final String algoliaApplicationId;
  private final String algoliaSearchApiKey;
  private final String productSearchIndexName;

  public URI toUri() {
    // 1) Algolia 검색 API URI 생성
    return URI.create(
        "https://"
            + algoliaApplicationId
            + "-dsn.algolia.net/1/indexes/"
            + encode(productSearchIndexName)
            + "/query");
  }

  public String toRequestBody(SearchCatalogsCommand command) {
    ObjectNode body = objectMapper.createObjectNode();

    // 1) 검색어 설정
    body.put("query", CatalogSearchPageSupport.valueOrEmpty(command.getTitle()));

    // 2) 페이지 크기 설정
    body.put("hitsPerPage", CatalogSearchPageSupport.resolveLimit(command.getLimit()));

    // 3) 페이지 번호 설정
    body.put("page", CatalogSearchPageSupport.resolveAlgoliaPage(command.getNextToken()));

    // 4) 필터 조건 설정
    String filters = toFilters(command);
    if (CatalogSearchPageSupport.hasText(filters)) {
      body.put("filters", filters);
    }

    // 5) 정렬 정보 전달
    if (CatalogSearchPageSupport.hasText(command.getSort())) {
      body.put("sort", command.getSort());
    }

    return body.toString();
  }

  public String applicationIdHeaderName() {
    return ALGOLIA_APPLICATION_ID_HEADER;
  }

  public String apiKeyHeaderName() {
    return ALGOLIA_API_KEY_HEADER;
  }

  public String contentTypeHeaderName() {
    return CONTENT_TYPE_HEADER;
  }

  public String contentType() {
    return APPLICATION_JSON;
  }

  private String toFilters(SearchCatalogsCommand command) {
    List<String> filters = new ArrayList<>();

    // 1) 검색 노출 상품만 조회
    filters.add(CommerceCatalogSearchDdbExpressions.searchableFilter());

    // 2) 판매 중 상품만 조회
    filters.add(CommerceCatalogSearchDdbExpressions.statusFilter(
        CommerceCatalogSearchDdbExpressions.statusOnSale()));

    // 3) 카테고리 필터 적용
    if (command.getCategory() != null) {
      filters.add(CommerceCatalogSearchDdbExpressions.categoryFilter(
          escapeFilterValue(command.getCategory())));
    }

    // 4) 태그 필터 적용
    if (command.getTags() != null && !command.getTags().isEmpty()) {
      List<String> tagFilters = command.getTags().stream()
          .map(CatalogTag::getCode)
          .map(this::escapeFilterValue)
          .map(CommerceCatalogSearchDdbExpressions::tagFilter)
          .toList();

      if (!tagFilters.isEmpty()) {
        filters.add(CommerceCatalogSearchDdbExpressions.tagAnyOfFilter(tagFilters));
      }
    }

    // 5) 최소 가격 필터 적용
    if (command.getMinPrice() != null) {
      filters.add(CommerceCatalogSearchDdbExpressions.minPriceFilter(command.getMinPrice()));
    }

    // 6) 최대 가격 필터 적용
    if (command.getMaxPrice() != null) {
      filters.add(CommerceCatalogSearchDdbExpressions.maxPriceFilter(command.getMaxPrice()));
    }

    return CommerceCatalogSearchDdbExpressions.andFilters(filters);
  }

  private String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }

  private String escapeFilterValue(String value) {
    return value == null ? "" : value.replace("'", "\\'");
  }

  public String getAlgoliaApplicationId() {
    return algoliaApplicationId;
  }

  public String getAlgoliaSearchApiKey() {
    return algoliaSearchApiKey;
  }

  public String getProductSearchIndexName() {
    return productSearchIndexName;
  }
}
