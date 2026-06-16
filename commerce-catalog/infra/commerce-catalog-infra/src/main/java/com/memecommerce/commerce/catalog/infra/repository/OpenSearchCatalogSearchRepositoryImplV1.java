package com.memecommerce.commerce.catalog.infra.repository;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.infra.mapper.OpenSearchCatalogSearchRequestMapper;
import com.memecommerce.commerce.catalog.infra.mapper.OpenSearchCatalogSearchResponseMapper;
import com.memecommerce.commerce.catalog.infra.search.CatalogSearchDocument;
import com.memecommerce.commerce.catalog.infra.search.CatalogSearchPageSupport;
import com.memecommerce.commerce.catalog.port.repository.CommerceCatalogSearchRepositoryV1;
import com.memecommerce.commerce.catalog.port.usecase.command.SearchCatalogsCommand;
import com.memecommerce.commerce.catalog.port.usecase.result.SearchCatalogResult;
import com.memecommerce.common.pagination.PageResult;
import java.io.IOException;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch.core.SearchResponse;

public class OpenSearchCatalogSearchRepositoryImplV1 implements CommerceCatalogSearchRepositoryV1 {

  private final OpenSearchClient openSearchClient;
  private final String productSearchIndexName;
  private final OpenSearchCatalogSearchRequestMapper requestMapper;
  private final OpenSearchCatalogSearchResponseMapper responseMapper;

  public OpenSearchCatalogSearchRepositoryImplV1(
      OpenSearchClient openSearchClient,
      String productSearchIndexName) {
    this.openSearchClient = openSearchClient;
    this.productSearchIndexName = productSearchIndexName;
    this.requestMapper = new OpenSearchCatalogSearchRequestMapper(productSearchIndexName);
    this.responseMapper = new OpenSearchCatalogSearchResponseMapper();
  }

  @Override
  public PageResult<SearchCatalogResult> search(SearchCatalogsCommand command) {
    validateCommand(command);

    try {
      SearchResponse<CatalogSearchDocument> response =
          openSearchClient.search(requestMapper.toSearchRequest(command), CatalogSearchDocument.class);
      return responseMapper.toPageResult(response, command);
    } catch (CommerceCatalogCustomException e) {
      throw e;
    } catch (IOException e) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.SEARCH_FAILED,
          "상품 검색 처리 중 OpenSearch 통신 오류가 발생했습니다.");
    } catch (RuntimeException e) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.SEARCH_FAILED,
          "상품 검색 처리 중 오류가 발생했습니다.");
    }
  }

  private void validateCommand(SearchCatalogsCommand command) {
    if (command == null) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.REQUIRED_OBJECTS,
          "SearchCatalogCommand 객체가 필요합니다.");
    }
    if (!CatalogSearchPageSupport.hasText(productSearchIndexName)) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.REQUIRED_FIELDS,
          "productSearchIndexName은 필수입니다.");
    }
  }
}
