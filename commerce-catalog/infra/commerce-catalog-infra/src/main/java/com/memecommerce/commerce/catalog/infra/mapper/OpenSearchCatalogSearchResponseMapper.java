package com.memecommerce.commerce.catalog.infra.mapper;

import com.memecommerce.commerce.catalog.infra.search.CatalogSearchDocument;
import com.memecommerce.commerce.catalog.infra.search.CatalogSearchPageSupport;
import com.memecommerce.commerce.catalog.port.usecase.command.SearchCatalogsCommand;
import com.memecommerce.commerce.catalog.port.usecase.result.SearchCatalogResult;
import com.memecommerce.common.pagination.PageResult;
import java.util.List;
import org.opensearch.client.opensearch.core.SearchResponse;
import org.opensearch.client.opensearch.core.search.Hit;

public final class OpenSearchCatalogSearchResponseMapper {

  public PageResult<SearchCatalogResult> toPageResult(
      SearchResponse<CatalogSearchDocument> response,
      SearchCatalogsCommand command
  ) {
    // 1) OpenSearch 문서를 port Result item으로 변환
    int limit = CatalogSearchPageSupport.resolveLimit(command.getLimit());
    List<SearchCatalogResult> fetchedItems = response.hits().hits().stream()
        .map(Hit::source)
        .filter(document -> document != null)
        .map(this::toResult)
        .toList();

    // 2) 다음 offset cursor 계산
    boolean hasMore = fetchedItems.size() > limit;
    List<SearchCatalogResult> items =
        hasMore ? fetchedItems.subList(0, limit) : fetchedItems;
    String nextToken = hasMore
        ? String.valueOf(CatalogSearchPageSupport.resolveOpenSearchFrom(command.getNextToken()) + limit)
        : null;

    // 3) PageResult 생성
    return PageResult.of(items, nextToken, hasMore);
  }

  private SearchCatalogResult toResult(CatalogSearchDocument document) {
    // 1) OpenSearch document를 port Result로 변환
    return SearchCatalogResult.of(
        document.getId(),
        document.getTitle(),
        document.getDescription(),
        document.getCategory(),
        document.getColor(),
        document.getSize(),
        document.getTags(),
        document.getPrice(),
        document.getCoverImageKey(),
        document.getSearchBoostScore(),
        document.getViewCount(),
        document.getCreatedAt()
    );
  }
}
