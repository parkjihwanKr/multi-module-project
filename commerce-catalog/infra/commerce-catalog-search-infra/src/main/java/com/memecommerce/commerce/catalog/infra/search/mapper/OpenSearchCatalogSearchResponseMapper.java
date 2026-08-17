package com.memecommerce.commerce.catalog.infra.search.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.infra.search.doc.CatalogSearchPageSupport;
import com.memecommerce.commerce.catalog.port.search.usecase.command.SearchCatalogsCommand;
import com.memecommerce.commerce.catalog.port.search.usecase.result.SearchCatalogResult;
import com.memecommerce.common.pagination.PageResult;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpenSearchCatalogSearchResponseMapper {

  private final ObjectMapper objectMapper;

  public PageResult<SearchCatalogResult> toPageResult(String responseBody, SearchCatalogsCommand command) {
    try {
      JsonNode hits = objectMapper.readTree(responseBody).path("hits").path("hits");
      List<SearchCatalogResult> fetchedItems = new ArrayList<>();
      for (JsonNode hit : hits) {
        JsonNode source = hit.path("_source");
        if (!source.isMissingNode() && !source.isNull()) {
          fetchedItems.add(toResult(source));
        }
      }

      int limit = CatalogSearchPageSupport.resolveLimit(command.getLimit());
      boolean hasMore = fetchedItems.size() > limit;
      List<SearchCatalogResult> items = hasMore
          ? fetchedItems.subList(0, limit)
          : fetchedItems;
      String nextToken = hasMore
          ? String.valueOf(CatalogSearchPageSupport.resolveOpenSearchFrom(command.getNextToken()) + limit)
          : null;
      return PageResult.of(items, nextToken, hasMore);
    } catch (Exception exception) {
      throw new IllegalStateException("OpenSearch 검색 응답을 해석할 수 없습니다.", exception);
    }
  }

  private SearchCatalogResult toResult(JsonNode source) {
    return SearchCatalogResult.of(
        text(source, "id"),
        text(source, "title"),
        text(source, "description"),
        text(source, "category"),
        text(source, "color"),
        text(source, "size"),
        texts(source.path("tags")),
        decimal(source, "price"),
        text(source, "coverImageKey"),
        nullableLong(source, "searchBoostScore"),
        nullableLong(source, "viewCount"),
        instant(source, "createdAt"));
  }

  private String text(JsonNode source, String field) {
    JsonNode value = source.path(field);
    return value.isMissingNode() || value.isNull() ? null : value.asText();
  }

  private List<String> texts(JsonNode source) {
    if (!source.isArray()) {
      return List.of();
    }
    List<String> values = new ArrayList<>();
    source.forEach(value -> values.add(value.asText()));
    return values;
  }

  private BigDecimal decimal(JsonNode source, String field) {
    String value = text(source, field);
    return value == null || value.isBlank() ? null : new BigDecimal(value);
  }

  private Long nullableLong(JsonNode source, String field) {
    JsonNode value = source.path(field);
    return value.isMissingNode() || value.isNull() ? null : value.asLong();
  }

  private Instant instant(JsonNode source, String field) {
    String value = text(source, field);
    if (value == null || value.isBlank()) {
      return null;
    }
    try {
      return Instant.parse(value);
    } catch (DateTimeParseException exception) {
      throw new IllegalArgumentException(field + "은 ISO-8601 Instant여야 합니다.", exception);
    }
  }
}
