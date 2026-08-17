package com.memecommerce.commerce.catalog.infra.search.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.infra.search.doc.CatalogSearchPageSupport;
import com.memecommerce.commerce.catalog.infra.search.mapper.OpenSearchCatalogSearchRequestMapper;
import com.memecommerce.commerce.catalog.infra.search.mapper.OpenSearchCatalogSearchResponseMapper;
import com.memecommerce.commerce.catalog.port.search.usecase.command.SearchCatalogsCommand;
import com.memecommerce.commerce.catalog.port.search.usecase.result.SearchCatalogResult;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.aws.opensearch.client.OpenSearchClient;
import com.memecommerce.platform.aws.opensearch.exception.OpenSearchException;

public class OpenSearchCatalogSearchRepositoryImplV1 {

  private final OpenSearchClient openSearchClient;
  private final String searchIndexName;
  private final OpenSearchCatalogSearchRequestMapper requestMapper;
  private final OpenSearchCatalogSearchResponseMapper responseMapper;

  public OpenSearchCatalogSearchRepositoryImplV1(
      OpenSearchClient openSearchClient,
      String searchIndexName,
      ObjectMapper objectMapper) {
    this.openSearchClient = openSearchClient;
    this.searchIndexName = searchIndexName;
    this.requestMapper = new OpenSearchCatalogSearchRequestMapper(objectMapper, searchIndexName);
    this.responseMapper = new OpenSearchCatalogSearchResponseMapper(objectMapper);
  }

  public PageResult<SearchCatalogResult> search(SearchCatalogsCommand command) {
    validateCommand(command);

    try {
      String responseBody = openSearchClient.execute(requestMapper.toSearchRequest(command)).body();
      return responseMapper.toPageResult(responseBody, command);
    } catch (CommerceCatalogCustomException exception) {
      throw exception;
    } catch (OpenSearchException exception) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.SEARCH_FAILED,
          "상품 검색 처리 중 OpenSearch 통신 오류가 발생했습니다.");
    } catch (RuntimeException exception) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.SEARCH_FAILED,
          "상품 검색 처리 중 오류가 발생했습니다.");
    }
  }

  private void validateCommand(SearchCatalogsCommand command) {
    if (command == null) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.REQUIRED_OBJECTS,
          "SearchCatalogsCommand 객체가 필요합니다.");
    }
    if (!CatalogSearchPageSupport.hasText(searchIndexName)) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.REQUIRED_FIELDS,
          "searchIndexName은 필수입니다.");
    }
  }
}
