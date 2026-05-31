package com.memecommerce.product.infra.mapper;

import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_CATEGORY;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_PRICE;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_SEARCHABLE;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_STATUS;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_TAGS;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.STATUS_ON_SALE;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.product.domain.entity.ProductTag;
import com.memecommerce.product.infra.search.ProductSearchPageSupport;
import com.memecommerce.product.port.usecase.command.SearchProductsCommand;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class AlgoliaProductSearchRequestMapper {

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

  public String toRequestBody(SearchProductsCommand command) {
    ObjectNode body = objectMapper.createObjectNode();

    // 1) 검색어 설정
    body.put("query", ProductSearchPageSupport.valueOrEmpty(command.getTitle()));

    // 2) 페이지 크기 설정
    body.put("hitsPerPage", ProductSearchPageSupport.resolveLimit(command.getLimit()));

    // 3) 페이지 번호 설정
    body.put("page", ProductSearchPageSupport.resolveAlgoliaPage(command.getNextToken()));

    // 4) 필터 조건 설정
    String filters = toFilters(command);
    if (ProductSearchPageSupport.hasText(filters)) {
      body.put("filters", filters);
    }

    // 5) 정렬 정보 전달
    if (ProductSearchPageSupport.hasText(command.getSort())) {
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

  private String toFilters(SearchProductsCommand command) {
    List<String> filters = new ArrayList<>();

    // 1) 검색 노출 상품만 조회
    filters.add(FIELD_SEARCHABLE + ":true");

    // 2) 판매 중 상품만 조회
    filters.add(FIELD_STATUS + ":'" + STATUS_ON_SALE + "'");

    // 3) 카테고리 필터 적용
    if (command.getCategory() != null) {
      filters.add(FIELD_CATEGORY + ":'" + escapeFilterValue(command.getCategory().getCode()) + "'");
    }

    // 4) 태그 필터 적용
    if (command.getTags() != null && !command.getTags().isEmpty()) {
      List<String> tagFilters = command.getTags().stream()
          .map(ProductTag::getCode)
          .map(this::escapeFilterValue)
          .map(code -> FIELD_TAGS + ":'" + code + "'")
          .toList();

      if (!tagFilters.isEmpty()) {
        filters.add("(" + String.join(" OR ", tagFilters) + ")");
      }
    }

    // 5) 최소 가격 필터 적용
    if (command.getMinPrice() != null) {
      filters.add(FIELD_PRICE + " >= " + command.getMinPrice());
    }

    // 6) 최대 가격 필터 적용
    if (command.getMaxPrice() != null) {
      filters.add(FIELD_PRICE + " <= " + command.getMaxPrice());
    }

    return String.join(" AND ", filters);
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