package com.memecommerce.product.infra.mapper;

import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_CATEGORY;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_CREATED_AT;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_PRICE;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_SEARCH_BOOST_SCORE;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_TAGS;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_VIEW_COUNT;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.infra.search.ProductSearchJsonReader;
import com.memecommerce.product.infra.search.ProductSearchPageSupport;
import com.memecommerce.product.port.usecase.result.SearchProductResult;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class AlgoliaProductSearchResponseMapper {

  private static final String PROVIDER_NAME = "Algolia";

  private final ObjectMapper objectMapper;
  private final ProductSearchJsonReader jsonReader;

  public PageResult<SearchProductResult> toPageResult(String body) {
    JsonNode root = readTree(body);
    JsonNode hitsNode = root.path("hits");

    // 1) Algolia hits를 검색 Result item으로 변환
    List<SearchProductResult> items = new ArrayList<>();
    if (hitsNode.isArray()) {
      for (JsonNode hit : hitsNode) {
        items.add(toResult(hit));
      }
    }

    // 2) 다음 페이지 커서 계산
    int page = root.path("page").asInt(ProductSearchPageSupport.DEFAULT_PAGE);
    int nbPages = root.path("nbPages").asInt(0);
    boolean hasMore = nbPages > 0 && page + 1 < nbPages;
    String nextCursor = hasMore ? String.valueOf(page + 1) : null;

    // 3) PageResult 생성
    return PageResult.of(items, nextCursor, hasMore);
  }

  private SearchProductResult toResult(JsonNode hit) {
    // 1) Algolia hit를 port Result로 변환
    return SearchProductResult.builder()
        .id(jsonReader.readText(hit, "id"))
        .title(jsonReader.readText(hit, "title"))
        .description(jsonReader.readText(hit, "description"))
        .category(jsonReader.readText(hit, FIELD_CATEGORY))
        .tags(jsonReader.readStringList(hit.path(FIELD_TAGS)))
        .price(jsonReader.readBigDecimal(hit, FIELD_PRICE))
        .coverImageKey(jsonReader.readText(hit, "coverImageKey"))
        .searchBoostScore(jsonReader.readLong(hit, FIELD_SEARCH_BOOST_SCORE))
        .viewCount(jsonReader.readLong(hit, FIELD_VIEW_COUNT))
        .createdAt(jsonReader.readInstant(hit, FIELD_CREATED_AT))
        .build();
  }

  private JsonNode readTree(String body) {
    try {
      return objectMapper.readTree(body);
    } catch (IOException e) {
      throw jsonReader.readFailed(PROVIDER_NAME);
    }
  }
}
