package com.memecommerce.product.infra.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.mapper.OpenSearchProductSearchRequestMapper;
import com.memecommerce.product.infra.mapper.OpenSearchProductSearchResponseMapper;
import com.memecommerce.product.infra.search.ProductSearchDocument;
import com.memecommerce.product.infra.search.ProductSearchPageSupport;
import com.memecommerce.product.port.repository.ProductSearchRepositoryV1;
import com.memecommerce.product.port.usecase.command.SearchProductsCommand;
import com.memecommerce.product.port.usecase.result.SearchProductResult;
import java.io.IOException;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch.core.SearchResponse;

public class OpenSearchProductSearchRepositoryImplV1 implements ProductSearchRepositoryV1 {

  private final OpenSearchClient openSearchClient;
  private final String productSearchIndexName;
  private final OpenSearchProductSearchRequestMapper requestMapper;
  private final OpenSearchProductSearchResponseMapper responseMapper;

  public OpenSearchProductSearchRepositoryImplV1(
      OpenSearchClient openSearchClient,
      String productSearchIndexName) {
    this.openSearchClient = openSearchClient;
    this.productSearchIndexName = productSearchIndexName;
    this.requestMapper = new OpenSearchProductSearchRequestMapper(productSearchIndexName);
    this.responseMapper = new OpenSearchProductSearchResponseMapper();
  }

  @Override
  public PageResult<SearchProductResult> search(SearchProductsCommand command) {
    validateCommand(command);

    try {
      SearchResponse<ProductSearchDocument> response =
          openSearchClient.search(requestMapper.toSearchRequest(command), ProductSearchDocument.class);
      return responseMapper.toPageResult(response, command);
    } catch (ProductCustomException e) {
      throw e;
    } catch (IOException e) {
      throw new ProductCustomException(
          ProductExceptionCode.PRODUCT_SEARCH_FAILED,
          "상품 검색 처리 중 OpenSearch 통신 오류가 발생했습니다.");
    } catch (RuntimeException e) {
      throw new ProductCustomException(
          ProductExceptionCode.PRODUCT_SEARCH_FAILED,
          "상품 검색 처리 중 오류가 발생했습니다.");
    }
  }

  private void validateCommand(SearchProductsCommand command) {
    if (command == null) {
      throw new ProductCustomException(
          ProductExceptionCode.REQUIRED_OBJECTS,
          "SearchProductsCommand 객체가 필요합니다.");
    }
    if (!ProductSearchPageSupport.hasText(productSearchIndexName)) {
      throw new ProductCustomException(
          ProductExceptionCode.REQUIRED_FIELDS,
          "productSearchIndexName은 필수입니다.");
    }
  }
}
