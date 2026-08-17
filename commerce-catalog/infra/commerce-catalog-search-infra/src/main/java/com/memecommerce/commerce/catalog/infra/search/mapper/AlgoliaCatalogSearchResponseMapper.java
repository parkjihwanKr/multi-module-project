package com.memecommerce.commerce.catalog.infra.search.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.infra.search.ddb.schema.CommerceCatalogSearchDdbSchema;
import com.memecommerce.commerce.catalog.infra.search.doc.CatalogSearchJsonReader;
import com.memecommerce.commerce.catalog.infra.search.doc.CatalogSearchPageSupport;
import com.memecommerce.commerce.catalog.port.search.usecase.result.SearchCatalogResult;
import com.memecommerce.common.pagination.PageResult;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class AlgoliaCatalogSearchResponseMapper {

  private static final String PROVIDER_NAME = "Algolia";

  private final ObjectMapper objectMapper;
  private final CatalogSearchJsonReader jsonReader;

  public PageResult<SearchCatalogResult> toPageResult(String body) {
    JsonNode root = readTree(body);
    JsonNode hitsNode = root.path("hits");

    // 1) Algolia hits를 검색 Result item으로 변환
    List<SearchCatalogResult> items = new ArrayList<>();
    if (hitsNode.isArray()) {
      for (JsonNode hit : hitsNode) {
        items.add(toResult(hit));
      }
    }

    // 2) 다음 페이지 커서 계산
    int page = root.path("page").asInt(CatalogSearchPageSupport.DEFAULT_PAGE);
    int nbPages = root.path("nbPages").asInt(0);
    boolean hasMore = nbPages > 0 && page + 1 < nbPages;
    String nextCursor = hasMore ? String.valueOf(page + 1) : null;

    // 3) PageResult 생성
    return PageResult.of(items, nextCursor, hasMore);
  }

  private SearchCatalogResult toResult(JsonNode hit) {
    // 1) Algolia hit를 port Result로 변환
    return SearchCatalogResult.builder()
        .id(jsonReader.readText(hit, CommerceCatalogSearchDdbSchema.FIELD_ID))
        .title(jsonReader.readText(hit, CommerceCatalogSearchDdbSchema.FIELD_TITLE))
        .description(jsonReader.readText(hit, CommerceCatalogSearchDdbSchema.FIELD_DESCRIPTION))
        .category(jsonReader.readText(hit, CommerceCatalogSearchDdbSchema.FIELD_CATEGORY))
        .tags(jsonReader.readStringList(hit.path(CommerceCatalogSearchDdbSchema.FIELD_TAGS)))
        .price(jsonReader.readBigDecimal(hit, CommerceCatalogSearchDdbSchema.FIELD_PRICE))
        .coverImageKey(jsonReader.readText(hit, CommerceCatalogSearchDdbSchema.FIELD_COVER_IMAGE_KEY))
        .searchBoostScore(jsonReader.readLong(hit, CommerceCatalogSearchDdbSchema.FIELD_SEARCH_BOOST_SCORE))
        .viewCount(jsonReader.readLong(hit, CommerceCatalogSearchDdbSchema.FIELD_VIEW_COUNT))
        .createdAt(jsonReader.readInstant(hit, CommerceCatalogSearchDdbSchema.FIELD_CREATED_AT))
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
