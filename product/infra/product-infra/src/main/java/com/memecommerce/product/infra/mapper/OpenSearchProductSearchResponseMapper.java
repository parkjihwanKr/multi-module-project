package com.memecommerce.product.infra.mapper;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.infra.search.ProductSearchDocument;
import com.memecommerce.product.infra.search.ProductSearchPageSupport;
import com.memecommerce.product.port.usecase.command.SearchProductsCommand;
import com.memecommerce.product.port.usecase.result.SearchProductResult;
import java.util.List;
import org.opensearch.client.opensearch.core.SearchResponse;
import org.opensearch.client.opensearch.core.search.Hit;

public final class OpenSearchProductSearchResponseMapper {

  public PageResult<SearchProductResult> toPageResult(
      SearchResponse<ProductSearchDocument> response,
      SearchProductsCommand command
  ) {
    // 1) OpenSearch 문서를 port Result item으로 변환
    int limit = ProductSearchPageSupport.resolveLimit(command.getLimit());
    List<SearchProductResult> fetchedItems = response.hits().hits().stream()
        .map(Hit::source)
        .filter(document -> document != null)
        .map(this::toResult)
        .toList();

    // 2) 다음 offset cursor 계산
    boolean hasMore = fetchedItems.size() > limit;
    List<SearchProductResult> items =
        hasMore ? fetchedItems.subList(0, limit) : fetchedItems;
    String nextToken = hasMore
        ? String.valueOf(ProductSearchPageSupport.resolveOpenSearchFrom(command.getNextToken()) + limit)
        : null;

    // 3) PageResult 생성
    return PageResult.of(items, nextToken, hasMore);
  }

  private SearchProductResult toResult(ProductSearchDocument document) {
    // 1) OpenSearch document를 port Result로 변환
    return SearchProductResult.of(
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
